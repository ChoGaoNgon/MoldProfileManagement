package vn.htmp.moldprofile.framework.enums;

import lombok.Getter;

/** Trạng thái phiếu sửa chữa khuôn (repairs.status). DB-code + nhãn hiển thị. */
@Getter
public enum ERepairStatus {
    OPEN("open", "Mở"),
    IN_PROGRESS("in_progress", "Đang sửa"),
    DONE("done", "Hoàn thành");

    private final String code;
    private final String label;

    ERepairStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static boolean isValid(String code) {
        for (ERepairStatus s : values()) {
            if (s.code.equals(code)) {
                return true;
            }
        }
        return false;
    }

    /** Enum theo code; null nếu code null/không khớp. */
    public static ERepairStatus fromCode(String code) {
        for (ERepairStatus s : values()) {
            if (s.code.equals(code)) {
                return s;
            }
        }
        return null;
    }
}
