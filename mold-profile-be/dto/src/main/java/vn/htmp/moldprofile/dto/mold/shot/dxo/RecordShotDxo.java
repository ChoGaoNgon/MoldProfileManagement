package vn.htmp.moldprofile.dto.mold.shot.dxo;

import lombok.Data;
import vn.htmp.moldprofile.dto.common.DXO;
import vn.htmp.moldprofile.dto.common.PRM;

import java.util.Date;

@Data
public class RecordShotDxo extends DXO {
    private Long moldId;
    private Date shotDate;
    private Long shots;
    private String note;

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
