package vn.htmp.moldprofile.dto.admin.user.request;

import vn.htmp.moldprofile.dto.admin.user.dxo.UserListDxo;
import vn.htmp.moldprofile.dto.common.PaginatedListRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.lang.reflect.InvocationTargetException;

@Data
@EqualsAndHashCode(callSuper = true)
public class UserListRequest extends PaginatedListRequest {

    @Override
    public UserListDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        UserListDxo dxo = new UserListDxo();
        dxo.setPageNum(this.getPageNum());
        dxo.setPageSize(this.getPageSize());
        return dxo;
    }
}
