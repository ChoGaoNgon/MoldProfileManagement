package vn.htmp.moldprofile.dto.mold.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.github.pagehelper.Page;
import lombok.Data;
import vn.htmp.moldprofile.dto.common.PageMeta;
import vn.htmp.moldprofile.dto.common.RESPONSE;
import vn.htmp.moldprofile.entity.generator.Mold;

import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Data
public class MoldListResponse extends RESPONSE {

    @JsonProperty("data")
    private List<MoldListData> data;

    @JsonProperty("page")
    private PageMeta page;

    public static MoldListResponse of(Page<Mold> page) {
        MoldListResponse r = new MoldListResponse();
        r.setData(page.getResult().stream().map(MoldListData::of).collect(Collectors.toList()));
        r.setPage(PageMeta.of(page));
        return r;
    }

    /** Cột danh sách (§3.2) + field thô cho gauge bảo trì (FE tự tính %). */
    @Data
    public static class MoldListData {
        private Long moldId;
        private String code, name, customer, model, stage, condition;
        private Long totalShots, shotsAfterMaint, maintShotThreshold;
        private Date lastMaintDate;
        private Integer maxMaintDays;

        public static MoldListData of(Mold m) {
            MoldListData d = new MoldListData();
            d.setMoldId(m.getMoldId());
            d.setCode(m.getCode());
            d.setName(m.getName());
            d.setCustomer(m.getCustomer());
            d.setModel(m.getModel());
            d.setStage(m.getStage());
            d.setCondition(m.getCondition());
            d.setTotalShots(m.getTotalShots());
            d.setShotsAfterMaint(m.getShotsAfterMaint());
            d.setMaintShotThreshold(m.getMaintShotThreshold());
            d.setLastMaintDate(m.getLastMaintDate());
            d.setMaxMaintDays(m.getMaxMaintDays());
            return d;
        }
    }
}
