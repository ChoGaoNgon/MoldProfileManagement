package vn.htmp.moldprofile.dto.mold.shot.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.RESPONSE;

/** Response POST /molds/{id}/shots — trạng thái shot khuôn sau khi cộng dồn. */
@Data
@EqualsAndHashCode(callSuper = false)
public class ShotRecordResponse extends RESPONSE {

    @JsonProperty("data")
    private ShotData data;

    public static ShotRecordResponse of(Long moldId, Long totalShots, Long shotsAfterMaint,
            Long maintShotThreshold, boolean dueByShot) {
        ShotRecordResponse r = new ShotRecordResponse();
        ShotData d = new ShotData();
        d.setMoldId(moldId);
        d.setTotalShots(totalShots);
        d.setShotsAfterMaint(shotsAfterMaint);
        d.setMaintShotThreshold(maintShotThreshold);
        d.setDueByShot(dueByShot);
        r.setData(d);
        return r;
    }

    @Data
    public static class ShotData {
        private Long moldId;
        private Long totalShots;
        private Long shotsAfterMaint;
        private Long maintShotThreshold;
        private boolean dueByShot;
    }
}
