package vn.htmp.moldprofile.dto.maintenance.dxo;

import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.DXO;
import vn.htmp.moldprofile.dto.common.PRM;
import vn.htmp.moldprofile.dto.maintenance.request.CheckItemInput;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class CompleteMaintenanceDxo extends DXO {

    /** recordId set từ path param bởi controller (không đọc từ request body). */
    private Long recordId;

    private String note;
    private List<CheckItemInput> checkResults;

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
