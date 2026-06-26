package vn.htmp.moldprofile.dto.admin.user.dxo;

import vn.htmp.moldprofile.dto.common.DXO;
import vn.htmp.moldprofile.dto.common.PRM;
import vn.htmp.moldprofile.entity.generator.User;
import lombok.Data;

@Data
public class UserDxo extends DXO {

    private String username;
    private String email;

    public User convertToUser() {
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        return user;
    }

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
