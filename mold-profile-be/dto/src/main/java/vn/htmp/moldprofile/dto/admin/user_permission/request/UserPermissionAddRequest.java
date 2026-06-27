package vn.htmp.moldprofile.dto.admin.user_permission.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import vn.htmp.moldprofile.dto.admin.user_permission.dxo.UserPermissionAddDxo;
import vn.htmp.moldprofile.dto.common.REQUEST;
import vn.htmp.moldprofile.framework.validation.ValidationPatterns;
import vn.htmp.moldprofile.framework.validation.annotation.RequiredNotBlank;
import lombok.Data;

import java.lang.reflect.InvocationTargetException;

@Data
public class UserPermissionAddRequest extends REQUEST {

    /** Set by controller from @PathVariable, not from JSON body. */
    private String empCode;

    @Schema(example = "USER_WRITE")
    @RequiredNotBlank
    private String permissionCode;

    @Schema(example = "GRANT", allowableValues = {"GRANT", "DENY"})
    @RequiredNotBlank
    @Pattern(regexp = ValidationPatterns.GRANT_OR_DENY)
    private String effect;

    @Override
    public UserPermissionAddDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        UserPermissionAddDxo dxo = new UserPermissionAddDxo();
        dxo.setEmpCode(this.empCode);
        dxo.setPermissionCode(this.permissionCode);
        dxo.setEffect(this.effect);
        return dxo;
    }
}
