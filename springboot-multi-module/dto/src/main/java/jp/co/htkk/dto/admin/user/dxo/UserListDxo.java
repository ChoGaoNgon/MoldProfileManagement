package jp.co.htkk.dto.admin.user.dxo;

import jp.co.htkk.dto.common.PRM;
import jp.co.htkk.dto.common.PaginatedListDxo;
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
