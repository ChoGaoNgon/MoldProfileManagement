package vn.htmp.moldprofile.business.service.mold;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;
import vn.htmp.moldprofile.dto.mold.cad.response.CadFileView;

import java.util.List;

/**
 * Upload/quản lý file CAD bất đồng bộ 2 pha (spec §16.2).
 * Pha 1 (sync): validate + lưu file + tạo row files(STORED) + link mold_cad_files.
 * Pha 2 (async): checksum SHA-256 → READY | FAILED (qua FileChecksumProcessor).
 */
public interface CadFileService {

    /**
     * Pha 1: lưu file CAD và tạo liên kết với khuôn.
     * Ném 404 nếu khuôn không tồn tại; 400 nếu ext không hợp lệ; 413 nếu vượt 200MB.
     * Trả CadFileView với status=STORED ngay sau khi lưu xong (pha 2 chạy nền).
     *
     * @param moldId ID khuôn chủ quản
     * @param file   File CAD được upload
     */
    CadFileView upload(Long moldId, MultipartFile file);

    /**
     * Danh sách file CAD active của khuôn, sắp xếp created_at DESC.
     * Ném 404 nếu khuôn không tồn tại.
     */
    List<CadFileView> list(Long moldId);

    /**
     * Trạng thái xử lý của 1 file (dùng cho FE poll sau upload).
     * Ném 404 nếu file không tồn tại / đã xóa mềm.
     */
    CadFileView status(Long fileId);

    /**
     * Tải file CAD về (streaming từ đĩa).
     * Ném 404 nếu file không tồn tại / đã xóa mềm.
     */
    Resource download(Long fileId);

    /**
     * Kích hoạt lại pha 2 trên file đã lưu (KHÔNG upload lại).
     * Dùng khi file ở trạng thái FAILED.
     * Ném 404 nếu file không tồn tại / đã xóa mềm.
     */
    void reprocess(Long fileId);

    /**
     * Xóa mềm file và link khuôn–file.
     * File vật lý trên đĩa sẽ được dọn bằng job P6 (open-item #3).
     * Ném 404 nếu file không tồn tại / đã xóa mềm.
     */
    void delete(Long fileId);
}
