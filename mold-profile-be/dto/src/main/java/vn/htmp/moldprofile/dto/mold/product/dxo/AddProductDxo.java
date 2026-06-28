package vn.htmp.moldprofile.dto.mold.product.dxo;

import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.DXO;
import vn.htmp.moldprofile.dto.common.PRM;

@Data
@EqualsAndHashCode(callSuper = true)
public class AddProductDxo extends DXO {

    /** moldId set từ path param bởi controller (không đọc từ request body). */
    private Long moldId;

    private String code;

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
