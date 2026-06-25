package jp.co.htkk.dto.admin.user_permission.dxo;

import jp.co.htkk.dto.common.DXO;
import jp.co.htkk.dto.common.PRM;
import jp.co.htkk.entity.generator.UserPermission;
import jp.co.htkk.framework.enums.EDeleteFlag;
import lombok.Data;

@Data
public class UserPermissionAddDxo extends DXO {
    private Long userId;
    private String permissionCode;
    private String effect;

    public UserPermission toEntity(Long permissionId) {
        UserPermission e = new UserPermission();
        e.setUserId(userId);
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
