package vn.htmp.moldprofile.dto.document.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.RESPONSE;

import java.util.List;

/**
 * Response danh sách tài liệu.
 * Shape JSON: {@code { "data": [ {...}, ... ] }}.
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class DocumentListResponse extends RESPONSE {

    @JsonProperty("data")
    private List<DocumentView> data;

    public static DocumentListResponse of(List<DocumentView> items) {
        DocumentListResponse r = new DocumentListResponse();
        r.setData(items);
        return r;
    }
}
