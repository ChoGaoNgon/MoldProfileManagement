package vn.htmp.moldprofile.dto.mold.dxo;

import lombok.Data;
import org.springframework.beans.BeanUtils;
import vn.htmp.moldprofile.dto.common.DXO;
import vn.htmp.moldprofile.dto.common.PRM;
import vn.htmp.moldprofile.entity.generator.Mold;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;

import java.math.BigDecimal;
import java.util.Date;

@Data
public class MoldUpdateDxo extends DXO {
    private Long moldId;
    private String code, name, customer, model, hiCode, dieNo, type, gateType, waterScrew,
            sprueDia, size, surface, moldTemp, plasticColor, plasticProp, coreMaterial,
            specialNote, hskClass, hskPos, moldPos, condition, status, runnerType, maintNote, note;
    private Integer cavity, hotRunner, oilValve, locatingRing, insertSets, lifters, sliders,
            datePins, connectors, gasCoils, dateYear, dateMonth, dateDay, maxMaintDays;
    private BigDecimal weight;
    private Long warrantyShots, maintShotThreshold;
    private Date receiveDate, planInspectDate, planMpDate;

    /** Sửa: giữ nguyên stage/total_shots (không set) — chỉ cập nhật field nghiệp vụ. */
    public Mold toEntity() {
        Mold m = new Mold();
        BeanUtils.copyProperties(this, m);
        m.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        return m;
    }

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
