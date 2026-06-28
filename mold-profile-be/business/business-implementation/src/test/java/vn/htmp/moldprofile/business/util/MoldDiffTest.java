package vn.htmp.moldprofile.business.util;

import org.junit.jupiter.api.Test;
import vn.htmp.moldprofile.entity.generator.Mold;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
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

    @Test
    void receiveDate_storedAsDateOnlyString() {
        // 2026-06-27 lúc nửa đêm theo giờ JVM → snapshot phải ra "2026-06-27" (không kèm giờ).
        LocalDate day = LocalDate.of(2026, 6, 27);
        Date d = Date.from(day.atStartOfDay(ZoneId.systemDefault()).toInstant());
        Mold m = mold("K3", "Tên", null);
        m.setReceiveDate(d);

        Object stored = MoldDiff.snapshot(m).get("receiveDate");
        assertEquals("2026-06-27", stored);                 // ngày-thuần
        assertFalse(String.valueOf(stored).contains("T"));  // không có phần giờ ISO
    }

    @Test
    void receiveDate_sameDayDifferentTime_notReportedAsChanged() {
        LocalDate day = LocalDate.of(2026, 6, 27);
        Date midnight = Date.from(day.atStartOfDay(ZoneId.systemDefault()).toInstant());
        Date noon = Date.from(day.atStartOfDay(ZoneId.systemDefault()).plusHours(12).toInstant());
        Mold before = mold("K4", "Tên", null);
        before.setReceiveDate(midnight);
        Mold after = mold("K4", "Tên", null);
        after.setReceiveDate(noon);

        // Cùng ngày (chỉ khác giờ) → không tính là thay đổi.
        assertFalse(MoldDiff.changes(before, after).containsKey("receiveDate"));
    }
}
