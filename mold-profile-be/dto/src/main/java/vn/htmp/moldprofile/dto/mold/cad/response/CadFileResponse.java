package vn.htmp.moldprofile.dto.mold.cad.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.RESPONSE;

/**
 * Response đơn cho 1 file CAD (upload, status poll).
 * Shape JSON: {@code { "data": { fileId, originalName, ext, sizeBytes, status, checksum, errorMessage, createdAt } }}.
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class CadFileResponse extends RESPONSE {

    @JsonProperty("data")
    private CadFileView data;

    public static CadFileResponse of(CadFileView view) {
        CadFileResponse r = new CadFileResponse();
        r.setData(view);
        return r;
    }
}
