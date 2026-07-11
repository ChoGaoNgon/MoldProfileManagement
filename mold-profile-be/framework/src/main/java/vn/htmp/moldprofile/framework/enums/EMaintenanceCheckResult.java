package vn.htmp.moldprofile.framework.enums;

import lombok.Getter;

/** Kết quả 1 dòng check sheet bảo dưỡng (maintenance_check_results.result). Bảo dưỡng #59. */
@Getter
public enum EMaintenanceCheckResult {
    PASS("pass", "Đạt"),
    MONITOR("monitor", "Theo dõi");

    private final String code;
    private final String label;

    EMaintenanceCheckResult(String code, String label) {
        this.code = code;
        this.label = label;
    }
}
