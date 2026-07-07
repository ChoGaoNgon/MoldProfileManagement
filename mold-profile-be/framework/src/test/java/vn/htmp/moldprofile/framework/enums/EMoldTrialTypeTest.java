package vn.htmp.moldprofile.framework.enums;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class EMoldTrialTypeTest {
    @Test void codes() {
        assertEquals("trial", EMoldTrialType.TRIAL.getCode());
        assertTrue(EMoldTrialType.isValid("send"));
        assertFalse(EMoldTrialType.isValid("xxx"));
        assertFalse(EMoldTrialType.isValid(null));
    }
}
