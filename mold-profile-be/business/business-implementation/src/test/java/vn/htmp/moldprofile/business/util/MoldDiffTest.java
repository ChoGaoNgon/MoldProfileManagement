package vn.htmp.moldprofile.business.util;

import org.junit.jupiter.api.Test;
import vn.htmp.moldprofile.entity.generator.Mold;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MoldDiffTest {

    private Mold mold(String code, String name, Integer cavity) {
        Mold m = new Mold();
        m.setCode(code);
        m.setName(name);
        m.setCavity(cavity);
        return m;
    }

    @Test
    void changes_returnsOnlyChangedFields_withFromTo() {
        Mold before = mold("K1", "Tên cũ", 2);
        Mold after = mold("K1", "Tên mới", 2);

        Map<String, Map<String, Object>> diff = MoldDiff.changes(before, after);

        assertTrue(diff.containsKey("name"));
        assertEquals("Tên cũ", diff.get("name").get("from"));
        assertEquals("Tên mới", diff.get("name").get("to"));
        assertFalse(diff.containsKey("code"));   // không đổi
        assertFalse(diff.containsKey("cavity")); // không đổi
    }

    @Test
    void snapshot_includesOnlyNonNullTrackedFields() {
        Map<String, Object> snap = MoldDiff.snapshot(mold("K2", "Tên", null));
        assertEquals("K2", snap.get("code"));
        assertEquals("Tên", snap.get("name"));
        assertFalse(snap.containsKey("cavity")); // null -> bỏ
    }
}
