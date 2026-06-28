package vn.htmp.moldprofile.dto.mold.cad.response;

import lombok.Data;
import vn.htmp.moldprofile.entity.generator.FileEntity;

import java.util.Date;

/**
 * Projection/holder dùng nội bộ giữa service và controller CAD.
 * Không kế thừa RESPONSE — chỉ là holder data; được bọc bởi CadFileResponse/CadFileListResponse.
 */
@Data
public class CadFileView {

    private Long fileId;
    private String originalName;
    /** Phần mở rộng lưu HOA trong DB (vd "STP"), dùng làm renderer key ở FE. */
    private String ext;
    private Long sizeBytes;
    /** Trạng thái vòng đời: STORED → PROCESSING → READY | FAILED. */
    private String status;
    private String checksum;
    private String errorMessage;
    private Date createdAt;

    /** Factory từ entity FileEntity. */
    public static CadFileView of(FileEntity f) {
        CadFileView v = new CadFileView();
        v.setFileId(f.getId());
        v.setOriginalName(f.getOriginalName());
        v.setExt(f.getExt());
        v.setSizeBytes(f.getSizeBytes());
        v.setStatus(f.getStatus());
        v.setChecksum(f.getChecksum());
        v.setErrorMessage(f.getErrorMessage());
        v.setCreatedAt(f.getCreatedAt());
        return v;
    }
}
