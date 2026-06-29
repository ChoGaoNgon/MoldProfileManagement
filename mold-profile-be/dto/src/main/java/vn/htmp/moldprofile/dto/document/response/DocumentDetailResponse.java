package vn.htmp.moldprofile.dto.document.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.RESPONSE;
import vn.htmp.moldprofile.entity.generator.Document;

import java.util.List;

/**
 * Response chi tiết 1 tài liệu kèm toàn bộ version active.
 * Shape JSON: {@code { "data": { documentId, name, category, versions: [...] } }}.
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class DocumentDetailResponse extends RESPONSE {

    @JsonProperty("data")
    private Detail data;

    /**
     * Xây response chi tiết tài liệu.
     *
     * @param category label text của category (đã resolve từ master_data qua category_id FK);
     *                 null nếu tài liệu chưa gắn category.
     */
    public static DocumentDetailResponse of(Document doc, String category, List<VersionView> versions) {
        Detail d = new Detail();
        d.setDocumentId(doc.getId());
        d.setName(doc.getName());
        // categoryId lấy thẳng từ entity (FK) để form sửa pre-select combobox;
        // category (label) là text hiển thị đã resolve từ master_data.
        d.setCategoryId(doc.getCategoryId());
        d.setCategory(category);
        d.setVersions(versions);
        DocumentDetailResponse r = new DocumentDetailResponse();
        r.setData(d);
        return r;
    }

    /** Nested data object cho shape JSON phẳng (documentId/name/categoryId/category/versions). */
    @Data
    public static class Detail {
        private Long documentId;
        private String name;
        /** FK master_data.id của danh mục (null nếu chưa gắn) — cho form sửa pre-select. */
        private Long categoryId;
        private String category;
        /** Danh sách version active, sắp xếp version_no DESC (hiện hành đầu tiên). */
        private List<VersionView> versions;
    }
}
