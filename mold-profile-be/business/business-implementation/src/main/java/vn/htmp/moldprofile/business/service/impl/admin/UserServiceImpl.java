package vn.htmp.moldprofile.business.service.impl.admin;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import vn.htmp.moldprofile.business.service.AbstractBaseService;
import vn.htmp.moldprofile.business.service.admin.UserService;
import vn.htmp.moldprofile.dto.admin.user.dxo.UserDxo;
import vn.htmp.moldprofile.dto.admin.user.dxo.UserListDxo;
import vn.htmp.moldprofile.entity.generator.User;
import vn.htmp.moldprofile.entity.generator.UserCriteria;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import vn.htmp.moldprofile.framework.exception.type.ServiceException;
import vn.htmp.moldprofile.persistence.dao.generator.UserMapper;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class UserServiceImpl extends AbstractBaseService implements UserService {

    private final UserMapper userMapper;

    @Override
    public User createUser(UserDxo dxo) {
        User user = dxo.convertToUser();
        userMapper.insertSelective(user);
        return user;
    }

    @Override
    public User getUser(Long userId) {
        UserCriteria criteria = new UserCriteria();
        criteria.createCriteria().andUserIdEqualTo(userId).andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        User user = userMapper.selectOneByExample(criteria);
        if (user == null) {
            throw new ServiceException(HttpStatus.NOT_FOUND, "User not found: " + userId);
        }
        return user;
    }

    @Override
    public Page<User> listUsers(UserListDxo dxo) {
        UserCriteria criteria = new UserCriteria();
        criteria.createCriteria().andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        criteria.setOrderByClause(User.Column.userId.asc());
        return PageHelper.startPage(dxo.getPageNum(), dxo.getPageSize())
                .doSelectPage(() -> userMapper.selectByExample(criteria));
    }
}
