package vn.htmp.moldprofile.dto.document.dxo;

import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.web.multipart.MultipartFile;
import vn.htmp.moldprofile.dto.common.DXO;
import vn.htmp.moldprofile.dto.common.PRM;

/**
 * DXO thêm version mới cho tài liệu.
 * Gán bởi controller từ @PathVariable (documentId) + @RequestParam (file, note).
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class AddVersionDxo extends DXO {
    private Long documentId;
    private MultipartFile file;
    /** Ghi chú về nội dung thay đổi (tuỳ chọn). */
    private String note;

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
