package vn.htmp.moldprofile.dto.mold.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import org.springframework.beans.BeanUtils;
import vn.htmp.moldprofile.dto.common.RESPONSE;
import vn.htmp.moldprofile.entity.generator.Mold;

import java.math.BigDecimal;
import java.util.Date;

@Data
public class MoldResponse extends RESPONSE {

    @JsonProperty("data")
    private MoldData data;

    public static MoldResponse of(Mold m) {
        MoldResponse r = new MoldResponse();
        MoldData d = new MoldData();
        BeanUtils.copyProperties(m, d); // copy mọi field trùng tên (gồm audit)
        r.setData(d);
        return r;
    }

    /** Toàn bộ field khuôn (đầy đủ cho tab Tổng quan). */
    @Data
    public static class MoldData {
        private Long moldId;
        private String code, name, customer, model, hiCode, dieNo, type, gateType, waterScrew,
                sprueDia, size, surface, moldTemp, plasticColor, plasticProp, coreMaterial,
                specialNote, hskClass, hskPos, moldPos, condition, status, runnerType, stage, maintNote, note;
        private Integer cavity, hotRunner, oilValve, locatingRing, insertSets, lifters, sliders,
                datePins, connectors, gasCoils, dateYear, dateMonth, dateDay, maxMaintDays;
        private BigDecimal weight;
        private Long warrantyShots, totalShots, shotsAtLastMaint, shotsAfterMaint, maintShotThreshold;
        private Date receiveDate, planInspectDate, planMpDate, lastProdDate, lastMaintDate, createdAt, updatedAt;
        private String createdBy, updatedBy;
    }
}
