package vn.htmp.moldprofile.dto.mold.dxo;

import lombok.Data;
import org.springframework.beans.BeanUtils;
import vn.htmp.moldprofile.dto.common.DXO;
import vn.htmp.moldprofile.dto.common.PRM;
import vn.htmp.moldprofile.entity.generator.Mold;
import vn.htmp.moldprofile.framework.enums.EDeleteFlag;
import vn.htmp.moldprofile.framework.enums.EMoldStage;
import vn.htmp.moldprofile.framework.enums.EMoldStatus;

import java.math.BigDecimal;
import java.util.Date;

@Data
public class MoldCreateDxo extends DXO {
    private String code, name, customer, model, hiCode, dieNo, type, gateType, waterScrew,
            sprueDia, size, surface, moldTemp, plasticColor, plasticProp, coreMaterial,
            specialNote, hskClass, hskPos, moldPos, condition, status, runnerType, maintNote, note;
    private Integer cavity, hotRunner, oilValve, locatingRing, insertSets, lifters, sliders,
            datePins, connectors, gasCoils, dateYear, dateMonth, dateDay, maxMaintDays;
    private BigDecimal weight;
    private Long warrantyShots, maintShotThreshold, initialShots;
    private Date receiveDate;

    /** Khuôn mới luôn ở giai đoạn develop (spec §5); audit do AuditInterceptor điền. */
    public Mold toEntity() {
        Mold m = new Mold();
        BeanUtils.copyProperties(this, m);
        m.setStage(EMoldStage.DEVELOP.getCode());
        // initialShots set CẢ total_shots lẫn shots_after_maint — khuôn mới chưa bảo dưỡng lần nào
        // nên "shot từ lúc bảo dưỡng gần nhất" bằng đúng số shot đã có sẵn lúc nhập.
        long shots = initialShots != null ? initialShots : 0L;
        m.setTotalShots(shots);
        m.setShotsAfterMaint(shots);
        m.setDelFlag(EDeleteFlag.NOT_DELETED.getCode());
        // Khuôn mới mặc định trạng thái "Hoạt động" nếu không nhập (spec §3.2/§4.3).
        if (m.getStatus() == null || m.getStatus().isBlank()) {
            m.setStatus(EMoldStatus.ACTIVE.getCode());
        }
        return m;
    }

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
