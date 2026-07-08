package vn.htmp.moldprofile.dto.mold.trial.dxo;

import lombok.Data;
import vn.htmp.moldprofile.dto.common.DXO;
import vn.htmp.moldprofile.dto.common.PRM;

@Data
public class ResolveConditionDxo extends DXO {

    /** conditionId set từ path param bởi controller (không đọc từ request body). */
    private Long conditionId;

    private Boolean resolved;

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
