package vn.htmp.moldprofile.dto.mold.cad.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.RESPONSE;

import java.util.List;

/**
 * Response danh sách file CAD của khuôn.
 * Shape JSON: {@code { "data": [ {...}, ... ] }}.
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class CadFileListResponse extends RESPONSE {

    @JsonProperty("data")
    private List<CadFileView> data;

    public static CadFileListResponse of(List<CadFileView> views) {
        CadFileListResponse r = new CadFileListResponse();
        r.setData(views);
        return r;
    }
}
