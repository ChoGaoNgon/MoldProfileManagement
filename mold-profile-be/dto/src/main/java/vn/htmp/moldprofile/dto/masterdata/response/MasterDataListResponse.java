package vn.htmp.moldprofile.dto.masterdata.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.RESPONSE;

import java.util.List;

/** Response envelope {data:[...]} cho danh sách master data. */
@Data
@EqualsAndHashCode(callSuper = false)
public class MasterDataListResponse extends RESPONSE {

    @JsonProperty("data")
    private List<MasterDataItem> data;

    public static MasterDataListResponse of(List<MasterDataItem> items) {
        MasterDataListResponse r = new MasterDataListResponse();
        r.setData(items);
        return r;
    }
}
