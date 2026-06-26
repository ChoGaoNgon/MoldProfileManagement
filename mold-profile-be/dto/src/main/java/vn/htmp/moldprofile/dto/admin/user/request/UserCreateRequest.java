package vn.htmp.moldprofile.dto.admin.user.request;

import io.swagger.v3.oas.annotations.media.Schema;
import vn.htmp.moldprofile.dto.admin.user.dxo.UserDxo;
import vn.htmp.moldprofile.dto.common.REQUEST;
import vn.htmp.moldprofile.framework.validation.annotation.RequiredNotBlank;
import lombok.Data;

import java.lang.reflect.InvocationTargetException;

@Data
public class UserCreateRequest extends REQUEST {

    @Schema(description = "User name", example = "taro")
    @RequiredNotBlank
    private String username;

    @Schema(description = "Email", example = "taro@example.com")
    @RequiredNotBlank
    private String email;

    @Override
    public UserDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        UserDxo dxo = new UserDxo();
        dxo.setUsername(this.username);
        dxo.setEmail(this.email);
        return dxo;
    }
}
