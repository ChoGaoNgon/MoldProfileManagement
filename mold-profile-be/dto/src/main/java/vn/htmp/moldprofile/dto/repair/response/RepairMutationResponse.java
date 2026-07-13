package vn.htmp.moldprofile.dto.repair.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.RESPONSE;

/** Response cho các thao tác mutate phiếu sửa chữa (tạo/bắt đầu/hoàn tất) — POST /molds/{id}/repairs. */
@Data
@EqualsAndHashCode(callSuper = false)
public class RepairMutationResponse extends RESPONSE {

    @JsonProperty("data")
    private RepairData data;

    public static RepairMutationResponse of(Long repairId, Long moldId, String status, String moldStatus) {
        RepairMutationResponse r = new RepairMutationResponse();
        RepairData d = new RepairData();
        d.setRepairId(repairId);
        d.setMoldId(moldId);
        d.setStatus(status);
        d.setMoldStatus(moldStatus);
        r.setData(d);
        return r;
    }

    @Data
    public static class RepairData {
        private Long repairId;
        private Long moldId;
        private String status;
        private String moldStatus;
    }
}
