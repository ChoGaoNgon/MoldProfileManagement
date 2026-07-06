package vn.htmp.moldprofile.framework.util;

import java.util.TimeZone;

/**
 * Chuẩn hoá múi giờ mặc định của JVM trước khi mở kết nối DB.
 *
 * JVM trên Windows (mapping "SE Asia Standard Time") báo múi giờ VN bằng alias cũ
 * "Asia/Saigon". PostgreSQL driver gửi tên này trong startup packet; tzdata mới
 * (Debian trixie — nền của image postgres:16 hiện tại) đã bỏ các alias legacy nên
 * server từ chối MỌI kết nối: {@code FATAL: invalid value for parameter "TimeZone"}.
 * Đổi về tên canonical cùng offset (GMT+7) — không thay đổi ngữ nghĩa thời gian.
 *
 * Gọi ở dòng ĐẦU TIÊN của {@code main} (api + batch), trước khi Spring khởi tạo
 * bất kỳ DataSource nào.
 */
public final class TimeZones {

    private static final String LEGACY_VIETNAM_ID = "Asia/Saigon";
    private static final String CANONICAL_VIETNAM_ID = "Asia/Ho_Chi_Minh";

    private TimeZones() {}

    /** Đổi default JVM từ alias legacy Asia/Saigon sang Asia/Ho_Chi_Minh; các múi giờ khác giữ nguyên. */
    public static void canonicalizeLegacyDefault() {
        if (LEGACY_VIETNAM_ID.equals(TimeZone.getDefault().getID())) {
            TimeZone.setDefault(TimeZone.getTimeZone(CANONICAL_VIETNAM_ID));
        }
    }
}
