package vn.htmp.moldprofile.dto.mold.product.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import vn.htmp.moldprofile.dto.common.RESPONSE;

import java.util.List;

@Data
public class ProductListResponse extends RESPONSE {

    @JsonProperty("data")
    private List<String> data;

    public static ProductListResponse of(List<String> codes) {
        ProductListResponse r = new ProductListResponse();
        r.setData(codes);
        return r;
    }
}
