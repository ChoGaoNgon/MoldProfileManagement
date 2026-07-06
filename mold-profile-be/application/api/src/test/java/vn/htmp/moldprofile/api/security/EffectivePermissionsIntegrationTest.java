package vn.htmp.moldprofile.api.security;

import vn.htmp.moldprofile.persistence.dao.custom.CustomUserPermissionMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class EffectivePermissionsIntegrationTest {

    @Autowired private CustomUserPermissionMapper mapper;
    @Autowired private JdbcTemplate jdbc;

    // From data.sql: HP0001=admin role ADMIN (perms USER_READ,USER_WRITE,permission.manage),
    //                HP0002=normal role USER (perm USER_READ).
    private static final String ADMIN = "HP0001";
    private static final String NORMAL = "HP0002";
    private static final long PERM_USER_WRITE = 2L;

    @AfterEach
    void cleanUserPermissions() {
        jdbc.update("DELETE FROM user_permissions");
    }

    @Test
    void normalUser_roleOnly_returnsRolePermissions() {
        List<String> perms = mapper.findEffectivePermissions(NORMAL);
        assertThat(Set.copyOf(perms)).containsExactlyInAnyOrder("USER_READ");
    }

    @Test
    void adminUser_roleOnly_returnsAllRolePermissions() {
        List<String> perms = mapper.findEffectivePermissions(ADMIN);
        assertThat(Set.copyOf(perms)).containsExactlyInAnyOrder("USER_READ", "USER_WRITE", "permission.manage");
    }

    @Test
    void grant_addsPermissionBeyondRole() {
        // normal (role USER) → only USER_READ from role
        jdbc.update(
            "INSERT INTO user_permissions (emp_code, permission_id, effect, created_by, updated_by) " +
            "VALUES (?, ?, 'GRANT', 'system', 'system')", NORMAL, PERM_USER_WRITE);

        List<String> perms = mapper.findEffectivePermissions(NORMAL);
        assertThat(Set.copyOf(perms)).containsExactlyInAnyOrder("USER_READ", "USER_WRITE");
    }

    @Test
    void grantOfPermissionAlreadyInRole_isIdempotent() {
        // admin already has USER_WRITE from role ADMIN; GRANT should not duplicate
        jdbc.update(
            "INSERT INTO user_permissions (emp_code, permission_id, effect, created_by, updated_by) " +
            "VALUES (?, ?, 'GRANT', 'system', 'system')", ADMIN, PERM_USER_WRITE);

        List<String> perms = mapper.findEffectivePermissions(ADMIN);
        assertThat(Set.copyOf(perms)).containsExactlyInAnyOrder("USER_READ", "USER_WRITE", "permission.manage");
        assertThat(perms.size()).isEqualTo(3);  // SELECT DISTINCT in mapper
    }

    @Test
    void deny_removesRoleInheritedPermission() {
        // admin has USER_WRITE via role ADMIN; DENY should remove it
        jdbc.update(
            "INSERT INTO user_permissions (emp_code, permission_id, effect, created_by, updated_by) " +
            "VALUES (?, ?, 'DENY', 'system', 'system')", ADMIN, PERM_USER_WRITE);

        List<String> perms = mapper.findEffectivePermissions(ADMIN);
        assertThat(Set.copyOf(perms)).containsExactlyInAnyOrder("USER_READ", "permission.manage");
        assertThat(perms).doesNotContain("USER_WRITE");
    }

    @Test
    void grantAndDenySamePermission_denyWins() {
        // normal: GRANT WRITE then change row to DENY — DENY must win.
        // Note: production schema has UNIQUE (emp_code, permission_id) WHERE del_flag=0,
        // so we INSERT then UPDATE effect to avoid the unique violation.
        jdbc.update(
            "INSERT INTO user_permissions (emp_code, permission_id, effect, created_by, updated_by) " +
            "VALUES (?, ?, 'GRANT', 'system', 'system')", NORMAL, PERM_USER_WRITE);
        jdbc.update("UPDATE user_permissions SET effect='DENY' WHERE emp_code=? AND permission_id=?",
                NORMAL, PERM_USER_WRITE);

        List<String> perms = mapper.findEffectivePermissions(NORMAL);
        assertThat(Set.copyOf(perms)).containsExactlyInAnyOrder("USER_READ");
    }

    @Test
    void softDeletedGrant_isIgnored() {
        jdbc.update(
            "INSERT INTO user_permissions (emp_code, permission_id, effect, del_flag, created_by, updated_by) " +
            "VALUES (?, ?, 'GRANT', 1, 'system', 'system')", NORMAL, PERM_USER_WRITE);

        List<String> perms = mapper.findEffectivePermissions(NORMAL);
        // del_flag=1 row must NOT add USER_WRITE
        assertThat(Set.copyOf(perms)).containsExactlyInAnyOrder("USER_READ");
    }

    @Test
    void softDeletedDeny_isIgnored_userKeepsRolePerm() {
        jdbc.update(
            "INSERT INTO user_permissions (emp_code, permission_id, effect, del_flag, created_by, updated_by) " +
            "VALUES (?, ?, 'DENY', 1, 'system', 'system')", ADMIN, PERM_USER_WRITE);

        List<String> perms = mapper.findEffectivePermissions(ADMIN);
        assertThat(Set.copyOf(perms)).containsExactlyInAnyOrder("USER_READ", "USER_WRITE", "permission.manage");
    }
}
