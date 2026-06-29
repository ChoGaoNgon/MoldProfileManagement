package vn.htmp.moldprofile.business.service.document;

import org.springframework.core.io.Resource;
import vn.htmp.moldprofile.dto.document.dxo.AddVersionDxo;
import vn.htmp.moldprofile.dto.document.dxo.CreateDocumentDxo;
import vn.htmp.moldprofile.dto.document.dxo.UpdateDocumentDxo;
import vn.htmp.moldprofile.dto.document.response.DocumentDetailResponse;
import vn.htmp.moldprofile.dto.document.response.DocumentView;
import vn.htmp.moldprofile.dto.document.response.VersionView;

import java.util.List;

/**
 * Thư viện tài liệu chung — upload 2 pha + versioning.
 * Pha 1 (sync): validate + lưu file + tạo version STORED.
 * Pha 2 (async, sau commit): checksum SHA-256 → READY | FAILED (qua FileChecksumProcessor).
 *
 * <p>Bao gồm 2 nhóm operation:</p>
 * <ul>
 *   <li>Global (mold_id IS NULL): list/get/create/updateMeta/delete/addVersion/download/reprocess/deleteVersion</li>
 *   <li>Mold-scoped (mold_id = moldId): listByMold/createForMold + các *Scoped (verify sở hữu)</li>
 * </ul>
 */
public interface DocumentService {

    /**
     * Danh sách tài liệu active kèm version hiện hành (version_no max active).
     */
    List<DocumentView> list();

    /**
     * Chi tiết tài liệu kèm toàn bộ version active, sắp xếp version_no DESC.
     * Ném 404 nếu tài liệu không tồn tại hoặc đã xóa mềm.
     */
    DocumentDetailResponse get(Long id);

    /**
     * Tạo tài liệu mới + version 1 (pha 1 sync). Trả DocumentView với status=STORED.
     * Pha 2 (checksum) kích hoạt sau commit. Ném 400 nếu ext không hỗ trợ; 413 nếu vượt 200MB.
     */
    DocumentView create(CreateDocumentDxo dxo);

    /**
     * Cập nhật metadata (tên + category). Không đụng file.
     * Ném 404 nếu tài liệu không tồn tại hoặc đã xóa mềm.
     */
    void updateMeta(UpdateDocumentDxo dxo);

    /**
     * Adapter cho bindingResultWithValidate — gọi updateMeta và trả null.
     * Dùng với {@code service::updateMetaDxo} trong controller PUT.
     */
    default Object updateMetaDxo(UpdateDocumentDxo dxo) {
        updateMeta(dxo);
        return null;
    }

    /**
     * Xóa mềm tài liệu và toàn bộ version của nó.
     * Ném 404 nếu tài liệu không tồn tại hoặc đã xóa mềm.
     */
    void delete(Long id);

    /**
     * Thêm version mới cho tài liệu (pha 1 sync); version_no = max_current + 1.
     * Pha 2 (checksum) kích hoạt sau commit. Ném 400/413 tương tự create.
     */
    VersionView addVersion(AddVersionDxo dxo);

    /**
     * Tải file của version về (streaming từ đĩa).
     * Ném 404 nếu version không tồn tại hoặc đã xóa mềm.
     */
    Resource download(Long documentId, Long versionId);

    /**
     * Lấy originalName của file version — dùng cho Content-Disposition header khi download.
     * Ném 404 nếu version không tồn tại hoặc đã xóa mềm.
     */
    String downloadName(Long documentId, Long versionId);

    /**
     * Kích hoạt lại pha 2 trên version đã lưu (KHÔNG upload lại).
     * Dùng khi file ở trạng thái FAILED.
     * Ném 404 nếu version không tồn tại hoặc đã xóa mềm.
     */
    void reprocess(Long documentId, Long versionId);

    /**
     * Xóa mềm 1 version. Ném 404 nếu không tồn tại hoặc đã xóa mềm.
     */
    void deleteVersion(Long documentId, Long versionId);

    // ---- Mold-scoped operations (tài liệu thuộc khuôn cụ thể) ----

    /**
     * Danh sách tài liệu active của khuôn kèm version hiện hành.
     * Ném 404 nếu khuôn không tồn tại hoặc đã xóa mềm.
     */
    List<DocumentView> listByMold(Long moldId);

    /**
     * Tạo tài liệu mới gắn với khuôn + version 1 (pha 1 sync).
     * Ném 404 nếu khuôn không tồn tại; 400/413 nếu file không hợp lệ.
     */
    DocumentView createForMold(Long moldId, CreateDocumentDxo dxo);

    /**
     * Chi tiết tài liệu khuôn kèm toàn bộ version active.
     * Ném 404 nếu tài liệu không thuộc khuôn hoặc đã xóa mềm.
     */
    DocumentDetailResponse getScoped(Long moldId, Long docId);

    /**
     * Cập nhật metadata (tên + category) của tài liệu thuộc khuôn.
     * Ném 404 nếu tài liệu không thuộc khuôn hoặc đã xóa mềm.
     */
    void updateMetaScoped(Long moldId, UpdateDocumentDxo dxo);

    /**
     * Xóa mềm tài liệu khuôn và toàn bộ version của nó.
     * Ném 404 nếu tài liệu không thuộc khuôn hoặc đã xóa mềm.
     */
    void deleteScoped(Long moldId, Long docId);

    /**
     * Thêm version mới cho tài liệu khuôn (pha 1 sync).
     * Ném 404 nếu tài liệu không thuộc khuôn; 400/413 nếu file không hợp lệ.
     */
    VersionView addVersionScoped(Long moldId, AddVersionDxo dxo);

    /**
     * Tải file của version về (streaming từ đĩa) — scope-verified.
     * Ném 404 nếu tài liệu/version không thuộc khuôn hoặc đã xóa mềm.
     */
    Resource downloadScoped(Long moldId, Long docId, Long versionId);

    /**
     * Lấy originalName của file version — dùng cho Content-Disposition khi download, scope-verified.
     * Ném 404 nếu tài liệu/version không thuộc khuôn hoặc đã xóa mềm.
     */
    String downloadNameScoped(Long moldId, Long docId, Long versionId);

    /**
     * Kích hoạt lại pha 2 trên version khuôn (KHÔNG upload lại).
     * Dùng khi file ở trạng thái FAILED.
     * Ném 404 nếu tài liệu/version không thuộc khuôn hoặc đã xóa mềm.
     */
    void reprocessScoped(Long moldId, Long docId, Long versionId);

    /**
     * Xóa mềm 1 version tài liệu khuôn.
     * Ném 404 nếu tài liệu/version không thuộc khuôn hoặc đã xóa mềm.
     */
    void deleteVersionScoped(Long moldId, Long docId, Long versionId);
}
