package vn.htmp.moldprofile.dto.mold.milestone.dxo;

import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.DXO;
import vn.htmp.moldprofile.dto.common.PRM;
import vn.htmp.moldprofile.dto.mold.milestone.request.MilestoneItem;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class SaveMilestonesDxo extends DXO {

    /** moldId set từ path param bởi controller (không đọc từ request body). */
    private Long moldId;

    private List<MilestoneItem> milestones;

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
