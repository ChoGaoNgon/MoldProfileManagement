package vn.htmp.moldprofile.api.security.adapter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import vn.htmp.moldprofile.persistence.dao.codien.CodienPermissionMapper;
import vn.htmp.moldprofile.security.port.GateUnavailableException;
import vn.htmp.moldprofile.security.port.MoldProfileAccessGate;

/**
 * Real codien-backed access gate, active only when {@code app.codien.enabled=true}. Queries the
 * read-only codien MySQL DB via {@link CodienPermissionMapper}. Any codien failure is surfaced as
 * {@link GateUnavailableException} so the bootstrap flow fails closed (denies) rather than 500s.
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "app.codien", name = "enabled", havingValue = "true")
public class CodienAccessGateAdapter implements MoldProfileAccessGate {

    private final CodienPermissionMapper mapper;

    public CodienAccessGateAdapter(CodienPermissionMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public boolean exists(long uid) {
        try {
            return mapper.existsEmployee(uid) > 0;
        } catch (Exception ex) {
            throw new GateUnavailableException("codien existsEmployee failed for uid=" + uid, ex);
        }
    }

    @Override
    public boolean hasMoldProfile(long uid) {
        try {
            return mapper.hasMoldProfile(uid).stream().anyMatch(c -> c != null && c > 0);
        } catch (Exception ex) {
            throw new GateUnavailableException("codien hasMoldProfile failed for uid=" + uid, ex);
        }
    }
}
