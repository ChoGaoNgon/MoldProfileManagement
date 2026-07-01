package vn.htmp.moldprofile.entity.projection;

import lombok.Data;

import java.util.Date;

/**
 * Projection cho query join documents ↔ document_versions ↔ files.
 * Trả 1 row / tài liệu, kèm thông tin version hiện hành (version_no lớn nhất active).
 * Đặt ở entity module để cả persistence (mapper) và dto (factory) dùng chung không circular.
 */
@Data
public class DocumentListRow {
    private Long documentId;
    private String name;
    /** FK master_data.id của danh mục (null nếu chưa gắn). */
    private Long categoryId;
    /** Label danh mục đã resolve từ master_data (null nếu chưa gắn / đã xóa). */
    private String category;
    /** ID của version hiện hành (có thể null nếu chưa có version active). */
    private Long currentVersionId;
    private Integer currentVersionNo;
    /** original_name từ bảng files của version hiện hành. */
    private String originalName;
    /** ext (HOA) từ bảng files. */
    private String ext;
    private Long sizeBytes;
    /** status của file version hiện hành (STORED/PROCESSING/READY/FAILED). */
    private String status;
    private Date currentCreatedAt;
    private String currentCreatedBy;
    /** Tổng số version active — đã đếm sẵn trong query, tránh N+1. */
    private Integer versionCount;
}
