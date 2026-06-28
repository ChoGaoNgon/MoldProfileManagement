package vn.htmp.moldprofile.dto.document.dxo;

import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.DXO;
import vn.htmp.moldprofile.dto.common.PRM;

/**
 * DXO cập nhật metadata tài liệu (tên + category).
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class UpdateDocumentDxo extends DXO {
    private Long documentId;
    private String name;
    private String category;

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
