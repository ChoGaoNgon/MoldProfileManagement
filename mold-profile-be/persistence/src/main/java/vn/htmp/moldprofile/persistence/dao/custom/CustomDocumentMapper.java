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
     * versionCount được gộp vào query — không cần gọi thêm countVersions per-item.
     * Chỉ trả tài liệu thư viện chung (mold_id IS NULL).
     */
    List<DocumentListRow> findListWithCurrentVersion();

    /**
     * Danh sách tài liệu active thuộc khuôn moldId + version hiện hành + versionCount.
     * WHERE d.mold_id = #{moldId} (thay IS NULL của thư viện chung).
     */
    List<DocumentListRow> findListWithCurrentVersionByMold(@Param("moldId") Long moldId);

    /**
     * 1 tài liệu active theo id + version hiện hành + versionCount — dùng sau create()
     * để tránh chạy lại toàn bộ list() rồi filter.
     */
    DocumentListRow findOneWithCurrentVersion(@Param("documentId") Long documentId);
}
