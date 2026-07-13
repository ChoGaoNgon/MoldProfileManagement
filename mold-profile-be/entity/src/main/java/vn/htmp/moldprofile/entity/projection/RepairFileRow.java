package vn.htmp.moldprofile.entity.projection;

import lombok.Data;

/** Projection join {@code repair_files} + {@code files} cho danh sách file đính kèm 1 phiếu sửa chữa. */
@Data
public class RepairFileRow {
    private Long fileId;
    private String originalName;
    private String contentType;
    private String ext;
}
