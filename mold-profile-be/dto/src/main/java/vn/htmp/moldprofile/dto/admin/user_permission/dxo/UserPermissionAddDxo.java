package vn.htmp.moldprofile.dto.admin.user_permission.dxo;

import vn.htmp.moldprofile.dto.common.DXO;
import vn.htmp.moldprofile.dto.common.PRM;
import vn.htmp.moldprofile.entity.generator.UserPermission;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import lombok.Data;

@Data
public class UserPermissionAddDxo extends DXO {
    private String empCode;
    private String permissionCode;
    private String effect;

    public UserPermission toEntity(Long permissionId) {
        UserPermission e = new UserPermission();
        e.setEmpCode(empCode);
        e.setPermissionId(permissionId);
        e.setEffect(effect);
        e.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        return e;
    }

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
