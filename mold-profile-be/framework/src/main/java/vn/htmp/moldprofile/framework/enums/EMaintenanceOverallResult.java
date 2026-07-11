package vn.htmp.moldprofile.framework.enums;

import lombok.Getter;

/**
 * Kết quả tổng bảo dưỡng (maintenance_records.overall_result) — tự tính lúc hoàn tất từ check sheet
 * ('Theo dõi' nếu có ≥1 dòng {@link EMaintenanceCheckResult#MONITOR}, ngược lại 'Đạt'). Cột DB lưu
 * THẲNG nhãn hiển thị (không tách code riêng như {@link EMoldStatus}) vì FE hiển thị nguyên văn.
 */
@Getter
public enum EMaintenanceOverallResult {
    PASS("Đạt"),
    MONITOR("Theo dõi");

    private final String label;

    EMaintenanceOverallResult(String label) {
        this.label = label;
    }
}
