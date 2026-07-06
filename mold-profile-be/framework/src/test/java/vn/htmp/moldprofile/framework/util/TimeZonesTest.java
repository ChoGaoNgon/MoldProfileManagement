package vn.htmp.moldprofile.framework.util;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.TimeZone;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TimeZonesTest {

    private TimeZone original;

    @BeforeEach
    void saveDefault() {
        original = TimeZone.getDefault();
    }

    @AfterEach
    void restoreDefault() {
        TimeZone.setDefault(original);
    }

    @Test
    void saigonAliasDuocChuanHoaVeHoChiMinh() {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Saigon"));
        TimeZones.canonicalizeLegacyDefault();
        assertEquals("Asia/Ho_Chi_Minh", TimeZone.getDefault().getID());
    }

    @Test
    void muiGioKhacGiuNguyen() {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"));
        TimeZones.canonicalizeLegacyDefault();
        assertEquals("Asia/Tokyo", TimeZone.getDefault().getID());
    }

    @Test
    void hoChiMinhCanonicalGiuNguyen() {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
        TimeZones.canonicalizeLegacyDefault();
        assertEquals("Asia/Ho_Chi_Minh", TimeZone.getDefault().getID());
    }
}
