package vn.htmp.moldprofile.dto.mold.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import org.springframework.beans.BeanUtils;
import vn.htmp.moldprofile.dto.common.RESPONSE;
import vn.htmp.moldprofile.entity.generator.Mold;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * Response cho GET /molds/{id}/overview — toàn bộ field khuôn + danh sách sản phẩm.
 * FE dùng để render tab Tổng quan (field groups + ProductChips + GaugeBar).
 */
@Data
public class MoldOverviewResponse extends RESPONSE {

    @JsonProperty("data")
    private OverviewData data;

    public static MoldOverviewResponse of(Mold mold, List<String> products) {
        MoldOverviewResponse r = new MoldOverviewResponse();
        OverviewData d = new OverviewData();
        BeanUtils.copyProperties(mold, d);
        d.setProducts(products);
        r.setData(d);
        return r;
    }

    /** Toàn bộ field khuôn (giống MoldData) + danh sách mã sản phẩm. */
    @Data
    public static class OverviewData {
        private Long moldId;
        private String code, name, customer, model, hiCode, dieNo, type, gateType, waterScrew,
                sprueDia, size, surface, moldTemp, plasticColor, plasticProp, coreMaterial,
                specialNote, hskClass, hskPos, moldPos, condition, status, runnerType, stage, maintNote, note;
        private Integer cavity, hotRunner, oilValve, locatingRing, insertSets, lifters, sliders,
                datePins, connectors, gasCoils, dateYear, dateMonth, dateDay, maxMaintDays;
        private BigDecimal weight;
        private Long warrantyShots, totalShots, shotsAtLastMaint, shotsAfterMaint, maintShotThreshold;
        private Date receiveDate, lastProdDate, lastMaintDate, createdAt, updatedAt;
        private String createdBy, updatedBy;

        /** Mã sản phẩm liên kết với khuôn này (active). */
        private List<String> products;
    }
}
