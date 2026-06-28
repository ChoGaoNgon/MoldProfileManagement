package vn.htmp.moldprofile.persistence.dao.custom;

import org.apache.ibatis.annotations.Param;
import vn.htmp.moldprofile.entity.projection.DocumentListRow;

import java.util.List;

/**
 * Join documents ↔ document_versions ↔ files để lấy danh sách tài liệu kèm version hiện hành.
 * Generated DocumentMapper không hỗ trợ join đa bảng nên cần custom mapper riêng.
 */
public interface CustomDocumentMapper {

    /**
     * Mỗi tài liệu active + version hiện hành (version_no lớn nhất active) + file của version đó.
     * Tài liệu chưa có version active thì currentVersionId = null (LEFT JOIN).
     */
    List<DocumentListRow> findListWithCurrentVersion();

    /**
     * Số version active của 1 tài liệu — dùng cho field versionCount trong DocumentView.
     */
    int countVersions(@Param("documentId") Long documentId);
}
