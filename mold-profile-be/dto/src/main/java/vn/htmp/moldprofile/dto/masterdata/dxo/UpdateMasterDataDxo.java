package vn.htmp.moldprofile.dto.masterdata.dxo;

import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.DXO;
import vn.htmp.moldprofile.dto.common.PRM;

/** DXO patch cho update master_data — mọi field đều optional (null = không đổi). */
@Data
@EqualsAndHashCode(callSuper = false)
public class UpdateMasterDataDxo extends DXO {

    private String value;

    private String label;

    private Integer sortOrder;

    private Short active;

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
