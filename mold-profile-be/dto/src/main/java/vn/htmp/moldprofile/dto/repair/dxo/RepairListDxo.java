package vn.htmp.moldprofile.dto.repair.dxo;

import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.PaginatedListDxo;
import vn.htmp.moldprofile.dto.common.PRM;

@Data
@EqualsAndHashCode(callSuper = true)
public class RepairListDxo extends PaginatedListDxo {
    private String status;
    private String keyword;

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
