package vn.htmp.moldprofile.api.security;

import org.junit.jupiter.api.Test;
import vn.htmp.moldprofile.api.security.adapter.StubAccessGate;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Behaviour of the config-driven stub gate the SSO bootstrap depends on while codien is deferred.
 * The real CodienAccessGateAdapter is exercised only against a live codien DB (enabled=true).
 */
class CodienAccessGateTest {

    @Test
    void stubGate_existsAndMoldProfile() {
        StubAccessGate gate = new StubAccessGate(Set.of(6925L), Set.of(6925L));
        assertThat(gate.exists(6925L)).isTrue();
        assertThat(gate.exists(999L)).isFalse();
        assertThat(gate.hasMoldProfile(6925L)).isTrue();
        assertThat(gate.hasMoldProfile(999L)).isFalse();
    }

    @Test
    void stubGate_existsButNoMoldProfile_isDeniedForNormalUser() {
        // A user can exist in the portal yet lack the MOLD_PROFILE grant (normal user -> denied).
        StubAccessGate gate = new StubAccessGate(Set.of(2L), Set.of());
        assertThat(gate.exists(2L)).isTrue();
        assertThat(gate.hasMoldProfile(2L)).isFalse();
    }
}
