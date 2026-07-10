package vn.htmp.moldprofile.dto.mold.handover.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.RESPONSE;
import vn.htmp.moldprofile.dto.mold.trial.response.MoldTrialListResponse.TrialFileData;
import vn.htmp.moldprofile.entity.generator.MoldHandover;

import java.util.Date;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = false)
public class HandoverResponse extends RESPONSE {

    /** null khi khuôn chưa được bàn giao (xem {@code GET /molds/{id}/handover}). */
    @JsonProperty("data")
    private HandoverData data;

    public static HandoverResponse of(HandoverData data) {
        HandoverResponse r = new HandoverResponse();
        r.setData(data);
        return r;
    }

    @Data
    public static class HandoverData {
        private Long id;
        @JsonFormat(pattern = "yyyy-MM-dd")
        private Date handoverDate;
        private String receiver;
        private String note;
        private List<TrialFileData> files;

        public static HandoverData of(MoldHandover h, List<TrialFileData> files) {
            HandoverData d = new HandoverData();
            d.setId(h.getId());
            d.setHandoverDate(h.getHandoverDate());
            d.setReceiver(h.getReceiver());
            d.setNote(h.getNote());
            d.setFiles(files);
            return d;
        }
    }
}
