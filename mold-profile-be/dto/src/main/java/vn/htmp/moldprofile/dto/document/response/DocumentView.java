package vn.htmp.moldprofile.dto.document.response;

import lombok.Data;
import vn.htmp.moldprofile.entity.projection.DocumentListRow;

import java.util.Date;

/**
 * View tóm tắt 1 tài liệu dùng trong danh sách.
 * Kèm thông tin version hiện hành + tổng số version active.
 */
@Data
public class DocumentView {
    private Long documentId;
    private String name;
    /** FK master_data.id của danh mục (null nếu chưa gắn) — cho FE pre-select combobox. */
    private Long categoryId;
    /** Label danh mục hiển thị (resolve từ master_data). */
    private String category;
    /** Tổng số version active. */
    private Integer versionCount;
    /** ID của version hiện hành (version_no max active). */
    private Long currentVersionId;
    private Integer currentVersionNo;
    private String originalName;
    /** Phần mở rộng HOA (vd "PDF"). */
    private String ext;
    private Long sizeBytes;
    /** Trạng thái file của version hiện hành. */
    private String status;
    private Date currentCreatedAt;
    private String currentCreatedBy;

    /**
     * Factory từ projection row + số version đã đếm riêng.
     */
    public static DocumentView of(DocumentListRow row, int versionCount) {
        DocumentView v = new DocumentView();
        v.setDocumentId(row.getDocumentId());
        v.setName(row.getName());
        v.setCategoryId(row.getCategoryId());
        v.setCategory(row.getCategory());
        v.setVersionCount(versionCount);
        v.setCurrentVersionId(row.getCurrentVersionId());
        v.setCurrentVersionNo(row.getCurrentVersionNo());
        v.setOriginalName(row.getOriginalName());
        v.setExt(row.getExt());
        v.setSizeBytes(row.getSizeBytes());
        v.setStatus(row.getStatus());
        v.setCurrentCreatedAt(row.getCurrentCreatedAt());
        v.setCurrentCreatedBy(row.getCurrentCreatedBy());
        return v;
    }
}
