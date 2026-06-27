package vn.htmp.moldprofile.api.security.adapter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import vn.htmp.moldprofile.security.port.MoldProfileAccessGate;

import java.util.Set;

/**
 * Config-driven stand-in for the codien access gate, active when {@code app.codien.enabled} is false
 * or absent (the default while the real codien connection is deferred). Seeded from
 * {@code app.codien.stub.existing-uids} / {@code app.codien.stub.moldprofile-uids}.
 */
@Component
@ConditionalOnProperty(prefix = "app.codien", name = "enabled", havingValue = "false", matchIfMissing = true)
public class StubAccessGate implements MoldProfileAccessGate {

    private final Set<Long> existingUids;
    private final Set<Long> moldProfileUids;

    public StubAccessGate(
            @Value("${app.codien.stub.existing-uids:}") Set<Long> existingUids,
            @Value("${app.codien.stub.moldprofile-uids:}") Set<Long> moldProfileUids) {
        this.existingUids = existingUids;
        this.moldProfileUids = moldProfileUids;
    }

    @Override
    public boolean exists(long uid) {
        return existingUids.contains(uid);
    }

    @Override
    public boolean hasMoldProfile(long uid) {
        return moldProfileUids.contains(uid);
    }
}
