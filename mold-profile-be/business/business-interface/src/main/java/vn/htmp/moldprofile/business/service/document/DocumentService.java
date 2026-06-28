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
}
