package vn.htmp.moldprofile.dto.masterdata.dxo;

import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.DXO;
import vn.htmp.moldprofile.dto.common.PRM;

@Data
@EqualsAndHashCode(callSuper = false)
public class CreateMasterDataDxo extends DXO {

    private String value;

    private String label;

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
