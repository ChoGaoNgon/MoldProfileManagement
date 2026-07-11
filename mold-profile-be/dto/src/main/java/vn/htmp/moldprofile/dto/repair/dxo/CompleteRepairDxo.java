package vn.htmp.moldprofile.dto.repair.dxo;

import lombok.Data;
import vn.htmp.moldprofile.dto.common.DXO;
import vn.htmp.moldprofile.dto.common.PRM;

import java.util.Date;

@Data
public class CompleteRepairDxo extends DXO {

    /** repairId set từ path param bởi controller (không đọc từ request body). */
    private Long repairId;

    private Date endDate;
    private String trialResult;

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
