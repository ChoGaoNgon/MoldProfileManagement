package vn.htmp.moldprofile.api.security.adapter;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import vn.htmp.moldprofile.security.port.HrDirectoryClient;
import vn.htmp.moldprofile.security.port.HrEmployee;

import java.util.List;

/**
 * No-network HR directory stand-in, active when {@code app.hr.enabled=false}. Keeps the
 * {@link vn.htmp.moldprofile.security.config.HrDirectoryCache} satisfiable without calling the real
 * HR API (used by the test profile and any env where HR is unreachable/deferred).
 */
@Component
@ConditionalOnProperty(prefix = "app.hr", name = "enabled", havingValue = "false")
public class StubHrDirectoryClient implements HrDirectoryClient {

    @Override
    public List<HrEmployee> fetchEmployees() {
        return List.of();
    }
}
