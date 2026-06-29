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

    public static DocumentDetailResponse of(Document doc, List<VersionView> versions) {
        Detail d = new Detail();
        d.setDocumentId(doc.getId());
        d.setName(doc.getName());
        // TODO(Task3): category resolved via MasterData join (category text → category_id FK)
        d.setVersions(versions);
        DocumentDetailResponse r = new DocumentDetailResponse();
        r.setData(d);
        return r;
    }

    /** Nested data object cho shape JSON phẳng (documentId/name/category/versions). */
    @Data
    public static class Detail {
        private Long documentId;
        private String name;
        private String category;
        /** Danh sách version active, sắp xếp version_no DESC (hiện hành đầu tiên). */
        private List<VersionView> versions;
    }
}
