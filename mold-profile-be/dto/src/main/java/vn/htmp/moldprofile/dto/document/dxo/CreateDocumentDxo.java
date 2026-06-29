package vn.htmp.moldprofile.dto.document.dxo;

import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.web.multipart.MultipartFile;
import vn.htmp.moldprofile.dto.common.DXO;
import vn.htmp.moldprofile.dto.common.PRM;

/**
 * DXO tạo tài liệu mới.
 * file không validate qua Jakarta (multipart, validate ext/size trong service).
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class CreateDocumentDxo extends DXO {
    private String name;
    private String category;
    /** Gán bởi controller sau khi bind name/category từ @RequestParam. */
    private MultipartFile file;

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
