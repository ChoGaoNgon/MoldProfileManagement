package vn.htmp.moldprofile.persistence.dao.custom;

import java.util.List;

public interface CustomUserAuthMapper {
    /** Row from users by emp_code (active only). */
    UserAuthRow findByEmpCode(String empCode);

    List<String> findRoleCodes(String empCode);

    List<String> findPermissionCodes(String empCode);

    class UserAuthRow {
        public String empCode;
        public String fullName;
        public Short delFlag;
    }
}
