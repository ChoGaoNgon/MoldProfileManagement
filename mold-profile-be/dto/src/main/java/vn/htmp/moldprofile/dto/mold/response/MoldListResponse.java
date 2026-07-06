package vn.htmp.moldprofile.dto.mold.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.github.pagehelper.Page;
import lombok.Data;
import vn.htmp.moldprofile.dto.common.PageMeta;
import vn.htmp.moldprofile.dto.common.RESPONSE;
import vn.htmp.moldprofile.entity.generator.Mold;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Data
public class MoldListResponse extends RESPONSE {

    @JsonProperty("data")
    private List<MoldListData> data;

    @JsonProperty("page")
    private PageMeta page;

    public static MoldListResponse of(Page<Mold> page, Map<Long, List<String>> productCodesByMold) {
        MoldListResponse r = new MoldListResponse();
        r.setData(page.getResult().stream()
                .map(m -> MoldListData.of(m, productCodesByMold.getOrDefault(m.getMoldId(), List.of())))
                .collect(Collectors.toList()));
        r.setPage(PageMeta.of(page));
        return r;
    }

    /** Cột danh sách (ToolingHub prototype) + field thô cho gauge bảo trì (FE tự tính %). */
    @Data
    public static class MoldListData {
        private Long moldId;
        private String code, name, customer, model, stage, condition, status;
        private String coreMaterial, size, runnerType, moldPos;
        private Integer cavity, locatingRing;
        private List<String> productCodes;
        private Long totalShots, shotsAfterMaint, maintShotThreshold;
        private Date lastMaintDate;
        private Integer maxMaintDays;

        public static MoldListData of(Mold m, List<String> productCodes) {
            MoldListData d = new MoldListData();
            d.setMoldId(m.getMoldId());
            d.setCode(m.getCode());
            d.setName(m.getName());
            d.setCustomer(m.getCustomer());
            d.setModel(m.getModel());
            d.setStage(m.getStage());
            d.setCondition(m.getCondition());
            d.setStatus(m.getStatus());
            d.setCoreMaterial(m.getCoreMaterial());
            d.setSize(m.getSize());
            d.setRunnerType(m.getRunnerType());
            d.setMoldPos(m.getMoldPos());
            d.setCavity(m.getCavity());
            d.setLocatingRing(m.getLocatingRing());
            d.setProductCodes(productCodes);
            d.setTotalShots(m.getTotalShots());
            d.setShotsAfterMaint(m.getShotsAfterMaint());
            d.setMaintShotThreshold(m.getMaintShotThreshold());
            d.setLastMaintDate(m.getLastMaintDate());
            d.setMaxMaintDays(m.getMaxMaintDays());
            return d;
        }
    }
}
