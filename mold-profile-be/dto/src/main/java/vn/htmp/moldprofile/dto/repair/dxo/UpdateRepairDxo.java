package vn.htmp.moldprofile.dto.repair.dxo;

import lombok.Data;
import vn.htmp.moldprofile.dto.common.DXO;
import vn.htmp.moldprofile.dto.common.PRM;

@Data
public class UpdateRepairDxo extends DXO {

    /** repairId set từ path param bởi controller (không đọc từ request body). */
    private Long repairId;

    private Long defectCategoryId;
    private String issue;
    private String cause;
    private String solution;
    private String plan;
    private Boolean canRun;

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
