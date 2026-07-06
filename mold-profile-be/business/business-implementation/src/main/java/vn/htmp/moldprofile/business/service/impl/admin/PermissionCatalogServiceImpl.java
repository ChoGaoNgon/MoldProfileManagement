package vn.htmp.moldprofile.business.service.impl.admin;

import vn.htmp.moldprofile.business.service.admin.PermissionCatalogService;
import vn.htmp.moldprofile.entity.generator.Permission;
import vn.htmp.moldprofile.entity.generator.PermissionCriteria;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import vn.htmp.moldprofile.persistence.dao.generator.PermissionMapper;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@AllArgsConstructor
public class PermissionCatalogServiceImpl implements PermissionCatalogService {

    private static final String UNCATEGORIZED = "Khác";

    private final PermissionMapper permissionMapper;

    @Override
    public List<CategoryGroup> catalog() {
        PermissionCriteria c = new PermissionCriteria();
        c.createCriteria().andDelFlagEqualTo(EDeleteFlag.NOT_DELETED.getCode());
        c.setOrderByClause(Permission.Column.category.asc() + ", " + Permission.Column.permissionId.asc());
        List<Permission> all = permissionMapper.selectByExample(c);

        // category null -> nhóm "Khác" để FE không có group rỗng nhãn.
        Map<String, List<Item>> grouped = new LinkedHashMap<>();
        for (Permission p : all) {
            String cat = p.getCategory() == null ? UNCATEGORIZED : p.getCategory();
            grouped.computeIfAbsent(cat, k -> new ArrayList<>())
                    .add(new Item(p.getPermissionCode(), p.getPermissionName()));
        }
        return grouped.entrySet().stream()
                .map(e -> new CategoryGroup(e.getKey(), List.copyOf(e.getValue())))
                .toList();
    }
}
