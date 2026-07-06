package vn.htmp.moldprofile.business.service.admin;

import java.util.List;

/**
 * Catalog quyền active, group theo {@code category} (§3.7 - màn Cấu hình quyền).
 */
public interface PermissionCatalogService {

    List<CategoryGroup> catalog();

    final class CategoryGroup {
        public final String category;
        public final List<Item> permissions;
        public CategoryGroup(String category, List<Item> permissions) {
            this.category = category;
            this.permissions = permissions;
        }
    }

    final class Item {
        public final String code;
        public final String name;
        public Item(String code, String name) {
            this.code = code;
            this.name = name;
        }
    }
}
