package vn.htmp.moldprofile.dto.mold.trial.dxo;

import lombok.Data;
import org.springframework.web.multipart.MultipartFile;
import vn.htmp.moldprofile.dto.common.DXO;
import vn.htmp.moldprofile.dto.common.PRM;

import java.util.Date;

@Data
public class RecordTrialDxo extends DXO {

    /** moldId set từ path param bởi controller (không đọc từ request body). */
    private Long moldId;

    private String type;

    private String result;

    private String defects;

    private String place;

    private String note;

    private Date eventDate;

    private MultipartFile[] files;

    private Long milestoneId;

    private String conditions;

    private MultipartFile[] conditionFiles;

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
