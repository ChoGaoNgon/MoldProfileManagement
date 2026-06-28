package vn.htmp.moldprofile.dto.document.response;

import lombok.Data;
import vn.htmp.moldprofile.entity.generator.DocumentVersion;
import vn.htmp.moldprofile.entity.generator.FileEntity;

import java.util.Date;

/**
 * View của 1 version tài liệu, kèm metadata file.
 * Shape JSON phục vụ FE poll + hiển thị lịch sử version.
 */
@Data
public class VersionView {
    private Long versionId;
    private Integer versionNo;
    private String note;
    private String originalName;
    /** Phần mở rộng HOA (vd "PDF"), dùng làm renderer key ở FE. */
    private String ext;
    private Long sizeBytes;
    /** Trạng thái vòng đời: STORED → PROCESSING → READY | FAILED. */
    private String status;
    private String checksum;
    private String errorMessage;
    private Date createdAt;
    private String createdBy;

    /**
     * Factory: ghép DocumentVersion + FileEntity thành VersionView.
     * fileEntity có thể null nếu row files bị xóa (edge case bảo vệ NPE).
     */
    public static VersionView of(DocumentVersion v, FileEntity f) {
        VersionView view = new VersionView();
        view.setVersionId(v.getId());
        view.setVersionNo(v.getVersionNo());
        view.setNote(v.getNote());
        view.setCreatedAt(v.getCreatedAt());
        view.setCreatedBy(v.getCreatedBy());
        if (f != null) {
            view.setOriginalName(f.getOriginalName());
            view.setExt(f.getExt());
            view.setSizeBytes(f.getSizeBytes());
            view.setStatus(f.getStatus());
            view.setChecksum(f.getChecksum());
            view.setErrorMessage(f.getErrorMessage());
        }
        return view;
    }
}
