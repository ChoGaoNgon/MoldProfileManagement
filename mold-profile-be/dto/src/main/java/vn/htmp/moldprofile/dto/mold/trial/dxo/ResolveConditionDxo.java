package vn.htmp.moldprofile.dto.mold.trial.dxo;

import lombok.Data;
import vn.htmp.moldprofile.dto.common.DXO;
import vn.htmp.moldprofile.dto.common.PRM;

import java.util.Date;

@Data
public class ResolveConditionDxo extends DXO {

    /** conditionId set từ path param bởi controller (không đọc từ request body). */
    private Long conditionId;

    private Boolean resolved;

    private Date resolvedAt;

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
