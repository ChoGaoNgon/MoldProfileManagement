package vn.htmp.moldprofile.framework.enums;

import lombok.Getter;

/** Trạng thái bản ghi bảo dưỡng (maintenance_records.status). Bảo dưỡng #59. */
@Getter
public enum EMaintenanceStatus {
    IN_PROGRESS("in_progress", "Đang bảo dưỡng"),
    COMPLETED("completed", "Đã hoàn tất");

    private final String code;
    private final String label;

    EMaintenanceStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static boolean isValid(String code) {
        for (EMaintenanceStatus s : values()) {
            if (s.code.equals(code)) {
                return true;
            }
        }
        return false;
    }
}
