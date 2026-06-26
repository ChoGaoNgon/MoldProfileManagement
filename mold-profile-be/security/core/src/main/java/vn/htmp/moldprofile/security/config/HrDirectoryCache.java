package vn.htmp.moldprofile.security.config;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.htmp.moldprofile.security.port.HrDirectoryClient;
import vn.htmp.moldprofile.security.port.HrEmployee;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * In-memory snapshot of the HR directory, keyed by MaNV. Loaded once at startup and refreshed on a
 * fixed schedule. The snapshot reference is {@code volatile} and swapped atomically; reads are
 * lock-free. On a reload error the previous snapshot is kept (we never serve an empty directory just
 * because HR was briefly unavailable).
 */
@Slf4j
@Component
public class HrDirectoryCache {

    private final HrDirectoryClient client;
    private volatile Map<String, HrEmployee> byMaNV = Map.of();

    public HrDirectoryCache(HrDirectoryClient client) {
        this.client = client;
    }

    // ISO-8601 duration (e.g. PT30M). fixedDelayString accepts a millis number or an ISO-8601 string,
    // NOT the "30m" suffix style, so the property value must be ISO-8601.
    @PostConstruct
    @Scheduled(fixedDelayString = "${app.hr.reload-interval:PT30M}")
    public void reload() {
        try {
            List<HrEmployee> employees = client.fetchEmployees();
            if (employees == null) {
                employees = List.of();
            }
            // Last-wins on duplicate MaNV; keeps the map total even with dirty source data.
            Map<String, HrEmployee> snapshot = employees.stream()
                    .filter(e -> e.maNV() != null)
                    .collect(Collectors.toMap(HrEmployee::maNV, Function.identity(), (a, b) -> b));
            this.byMaNV = Map.copyOf(snapshot);
            log.info("HR directory reloaded: {} employees", this.byMaNV.size());
        } catch (Exception ex) {
            // Fail-soft: keep the previous snapshot so a transient HR outage doesn't blank the cache.
            log.error("HR directory reload failed; keeping previous snapshot of {} employees: {}",
                    byMaNV.size(), ex.getMessage());
        }
    }

    public Optional<HrEmployee> findByMaNV(String maNV) {
        return Optional.ofNullable(byMaNV.get(maNV));
    }

    public List<HrEmployee> all() {
        return List.copyOf(byMaNV.values());
    }
}
