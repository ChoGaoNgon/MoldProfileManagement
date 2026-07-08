package vn.htmp.moldprofile.dto.mold.dxo;

import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.PaginatedListDxo;
import vn.htmp.moldprofile.dto.common.PRM;

@Data
@EqualsAndHashCode(callSuper = true)
public class MoldListDxo extends PaginatedListDxo {
    private String keyword;
    private String stage;
    private Boolean delayed;

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
