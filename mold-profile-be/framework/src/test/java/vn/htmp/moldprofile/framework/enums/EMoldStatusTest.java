package vn.htmp.moldprofile.framework.enums;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EMoldStatusTest {
    @Test
    void codeAndLabelMatch() {
        assertEquals("active", EMoldStatus.ACTIVE.getCode());
        assertEquals("Hoạt động", EMoldStatus.ACTIVE.getLabel());
        assertEquals("Sửa chữa", EMoldStatus.REPAIR.getLabel());
    }

    @Test
    void isValidChecksKnownCodes() {
        assertTrue(EMoldStatus.isValid("maintenance"));
        assertFalse(EMoldStatus.isValid("unknown"));
        assertFalse(EMoldStatus.isValid(null));
    }

    @Test
    void fromCodeReturnsEnumOrNull() {
        assertEquals(EMoldStatus.STOPPED, EMoldStatus.fromCode("stopped"));
        assertNull(EMoldStatus.fromCode("xxx"));
        assertNull(EMoldStatus.fromCode(null));
    }
}
