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

    // From data.sql: user 1=admin role ADMIN (perms USER_READ,USER_WRITE,RBAC_MANAGE),
    //                user 2=normal role USER (perm USER_READ).
    private static final long ADMIN_ID = 1L;
    private static final long NORMAL_ID = 2L;
    private static final long PERM_USER_READ = 1L;
    private static final long PERM_USER_WRITE = 2L;

    @AfterEach
    void cleanUserPermissions() {
        jdbc.update("DELETE FROM user_permissions");
    }

    @Test
    void normalUser_roleOnly_returnsRolePermissions() {
        List<String> perms = mapper.findEffectivePermissions(NORMAL_ID);
        assertThat(Set.copyOf(perms)).containsExactlyInAnyOrder("USER_READ");
    }

    @Test
    void adminUser_roleOnly_returnsAllRolePermissions() {
        List<String> perms = mapper.findEffectivePermissions(ADMIN_ID);
        assertThat(Set.copyOf(perms)).containsExactlyInAnyOrder("USER_READ", "USER_WRITE", "RBAC_MANAGE");
    }

    @Test
    void grant_addsPermissionBeyondRole() {
        // normal (role USER) → only USER_READ from role
        jdbc.update(
            "INSERT INTO user_permissions (user_id, permission_id, effect, created_by, updated_by) " +
            "VALUES (?, ?, 'GRANT', 0, 0)", NORMAL_ID, PERM_USER_WRITE);

        List<String> perms = mapper.findEffectivePermissions(NORMAL_ID);
        assertThat(Set.copyOf(perms)).containsExactlyInAnyOrder("USER_READ", "USER_WRITE");
    }

    @Test
    void grantOfPermissionAlreadyInRole_isIdempotent() {
        // admin already has USER_WRITE from role ADMIN; GRANT should not duplicate
        jdbc.update(
            "INSERT INTO user_permissions (user_id, permission_id, effect, created_by, updated_by) " +
            "VALUES (?, ?, 'GRANT', 0, 0)", ADMIN_ID, PERM_USER_WRITE);

        List<String> perms = mapper.findEffectivePermissions(ADMIN_ID);
        assertThat(Set.copyOf(perms)).containsExactlyInAnyOrder("USER_READ", "USER_WRITE", "RBAC_MANAGE");
        assertThat(perms.size()).isEqualTo(3);  // SELECT DISTINCT in mapper
    }

    @Test
    void deny_removesRoleInheritedPermission() {
        // admin has USER_WRITE via role ADMIN; DENY should remove it
        jdbc.update(
            "INSERT INTO user_permissions (user_id, permission_id, effect, created_by, updated_by) " +
            "VALUES (?, ?, 'DENY', 0, 0)", ADMIN_ID, PERM_USER_WRITE);

        List<String> perms = mapper.findEffectivePermissions(ADMIN_ID);
        assertThat(Set.copyOf(perms)).containsExactlyInAnyOrder("USER_READ", "RBAC_MANAGE");
        assertThat(perms).doesNotContain("USER_WRITE");
    }

    @Test
    void grantAndDenySamePermission_denyWins() {
        // normal: GRANT WRITE then change row to DENY — DENY must win.
        // Note: production schema has UNIQUE (user_id, permission_id) WHERE del_flag=0,
        // so we INSERT then UPDATE effect to avoid the unique violation.
        jdbc.update(
            "INSERT INTO user_permissions (user_id, permission_id, effect, created_by, updated_by) " +
            "VALUES (?, ?, 'GRANT', 0, 0)", NORMAL_ID, PERM_USER_WRITE);
        jdbc.update("UPDATE user_permissions SET effect='DENY' WHERE user_id=? AND permission_id=?",
                NORMAL_ID, PERM_USER_WRITE);

        List<String> perms = mapper.findEffectivePermissions(NORMAL_ID);
        assertThat(Set.copyOf(perms)).containsExactlyInAnyOrder("USER_READ");
    }

    @Test
    void softDeletedGrant_isIgnored() {
        jdbc.update(
            "INSERT INTO user_permissions (user_id, permission_id, effect, del_flag, created_by, updated_by) " +
            "VALUES (?, ?, 'GRANT', 1, 0, 0)", NORMAL_ID, PERM_USER_WRITE);

        List<String> perms = mapper.findEffectivePermissions(NORMAL_ID);
        // del_flag=1 row must NOT add USER_WRITE
        assertThat(Set.copyOf(perms)).containsExactlyInAnyOrder("USER_READ");
    }

    @Test
    void softDeletedDeny_isIgnored_userKeepsRolePerm() {
        jdbc.update(
            "INSERT INTO user_permissions (user_id, permission_id, effect, del_flag, created_by, updated_by) " +
            "VALUES (?, ?, 'DENY', 1, 0, 0)", ADMIN_ID, PERM_USER_WRITE);

        List<String> perms = mapper.findEffectivePermissions(ADMIN_ID);
        assertThat(Set.copyOf(perms)).containsExactlyInAnyOrder("USER_READ", "USER_WRITE", "RBAC_MANAGE");
    }
}
