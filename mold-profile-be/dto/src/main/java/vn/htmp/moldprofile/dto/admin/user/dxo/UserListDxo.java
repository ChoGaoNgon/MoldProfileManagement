package vn.htmp.moldprofile.dto.admin.user.dxo;

import vn.htmp.moldprofile.dto.common.PRM;
import vn.htmp.moldprofile.dto.common.PaginatedListDxo;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class UserListDxo extends PaginatedListDxo {

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
