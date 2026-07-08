package vn.htmp.moldprofile.dto.mold.milestone.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import lombok.Data;
import org.springframework.beans.BeanUtils;
import vn.htmp.moldprofile.dto.common.REQUEST;
import vn.htmp.moldprofile.dto.mold.milestone.dxo.SaveMilestonesDxo;

import java.lang.reflect.InvocationTargetException;
import java.util.List;

/** Request bulk upsert (theo code) danh sách mốc kế hoạch của 1 khuôn. */
@Data
public class SaveMilestonesRequest extends REQUEST {

    /** Set bởi controller từ path param {id} — không lấy từ request body. */
    @Schema(hidden = true)
    private Long moldId;

    @Valid
    private List<MilestoneItem> milestones;

    @Override
    public SaveMilestonesDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        SaveMilestonesDxo dxo = new SaveMilestonesDxo();
        BeanUtils.copyProperties(this, dxo);
        return dxo;
    }
}
