package vn.htmp.moldprofile.business.service.admin;

import com.github.pagehelper.Page;
import vn.htmp.moldprofile.dto.admin.user.dxo.UserDxo;
import vn.htmp.moldprofile.dto.admin.user.dxo.UserListDxo;
import vn.htmp.moldprofile.entity.generator.User;

public interface UserService {

    User createUser(UserDxo dxo);

    User getUser(Long userId);

    Page<User> listUsers(UserListDxo dxo);
}
