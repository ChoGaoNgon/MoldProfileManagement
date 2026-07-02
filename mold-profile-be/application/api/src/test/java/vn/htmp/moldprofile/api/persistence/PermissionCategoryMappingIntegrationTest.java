package vn.htmp.moldprofile.api.persistence;

import vn.htmp.moldprofile.entity.generator.Permission;
import vn.htmp.moldprofile.persistence.dao.generator.PermissionMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class PermissionCategoryMappingIntegrationTest {

    @Autowired private PermissionMapper permissionMapper;

    @Test
    void selectReturnsCategory() {
        Permission p = permissionMapper.selectByPrimaryKey(3L); // permission.manage
        assertThat(p.getCategory()).isEqualTo("Hệ thống");
        Permission mold = permissionMapper.selectByPrimaryKey(4L); // mold.view
        assertThat(mold.getCategory()).isEqualTo("Quản lý khuôn");
    }
}
