package vn.htmp.moldprofile.dto.document.dxo;

import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.DXO;
import vn.htmp.moldprofile.dto.common.PRM;

/**
 * DXO cập nhật metadata tài liệu (tên + categoryId).
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class UpdateDocumentDxo extends DXO {
    private Long documentId;
    private String name;
    /** ID danh mục tài liệu (master_data.id), nullable. */
    private Long categoryId;

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
