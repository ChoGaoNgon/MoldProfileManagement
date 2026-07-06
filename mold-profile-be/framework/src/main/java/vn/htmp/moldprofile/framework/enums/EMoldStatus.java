package vn.htmp.moldprofile.framework.enums;

import lombok.Getter;

/** Trạng thái vận hành khuôn (molds.status). DB-code + nhãn hiển thị. Slice 1 ToolingHub. */
@Getter
public enum EMoldStatus {
    ACTIVE("active", "Hoạt động"),
    MAINTENANCE("maintenance", "Bảo dưỡng"),
    REPAIR("repair", "Sửa chữa"),
    STOPPED("stopped", "Dừng");

    private final String code;
    private final String label;

    EMoldStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static boolean isValid(String code) {
        for (EMoldStatus s : values()) {
            if (s.code.equals(code)) {
                return true;
            }
        }
        return false;
    }

    /** Enum theo code; null nếu code null/không khớp. */
    public static EMoldStatus fromCode(String code) {
        for (EMoldStatus s : values()) {
            if (s.code.equals(code)) {
                return s;
            }
        }
        return null;
    }
}
