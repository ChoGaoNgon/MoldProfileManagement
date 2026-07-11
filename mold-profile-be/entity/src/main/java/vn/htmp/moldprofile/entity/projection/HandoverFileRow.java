package vn.htmp.moldprofile.entity.projection;

import lombok.Data;

/** Projection join {@code mold_handover_files} + {@code files} cho danh sách hồ sơ đính kèm 1 bản ghi bàn giao. */
@Data
public class HandoverFileRow {
    private Long fileId;
    private String originalName;
    private String contentType;
    private String ext;
}
