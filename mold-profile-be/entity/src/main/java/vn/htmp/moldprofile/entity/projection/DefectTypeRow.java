package vn.htmp.moldprofile.entity.projection;

import lombok.Data;

/** Dòng danh mục lỗi (master_data category defectType) cho GET /defect-types. */
@Data
public class DefectTypeRow {
    private Long id;
    private String label;
}
