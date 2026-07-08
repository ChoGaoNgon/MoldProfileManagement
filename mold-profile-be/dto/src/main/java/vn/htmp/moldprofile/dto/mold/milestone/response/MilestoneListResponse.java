package vn.htmp.moldprofile.dto.mold.milestone.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.RESPONSE;
import vn.htmp.moldprofile.entity.projection.MoldMilestoneView;

import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Response danh sách mốc kế hoạch của 1 khuôn (order seq ASC).
 * Shape JSON: {@code { "data": [ {...}, ... ] }}.
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class MilestoneListResponse extends RESPONSE {

    @JsonProperty("data")
    private List<MilestoneData> data;

    public static MilestoneListResponse of(List<MoldMilestoneView> views) {
        MilestoneListResponse r = new MilestoneListResponse();
        r.setData(views.stream().map(MilestoneData::of).collect(Collectors.toList()));
        return r;
    }

    @Data
    public static class MilestoneData {
        private Long id;
        private String code;
        private String label;
        private Integer seq;
        private Date planDate;
        private Date actualDate;
        private Long trialId;
        private boolean late;

        public static MilestoneData of(MoldMilestoneView v) {
            MilestoneData d = new MilestoneData();
            d.setId(v.getId());
            d.setCode(v.getCode());
            d.setLabel(v.getLabel());
            d.setSeq(v.getSeq());
            d.setPlanDate(v.getPlanDate());
            d.setActualDate(v.getActualDate());
            d.setTrialId(v.getTrialId());
            d.setLate(v.getLate() != null && v.getLate() == 1);
            return d;
        }
    }
}
