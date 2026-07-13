package vn.htmp.moldprofile.dto.repair.dxo;

import lombok.Data;
import org.springframework.web.multipart.MultipartFile;
import vn.htmp.moldprofile.dto.common.DXO;
import vn.htmp.moldprofile.dto.common.PRM;

import java.util.Date;

@Data
public class CreateRepairDxo extends DXO {

    /** moldId set từ path param bởi controller (không đọc từ request body). */
    private Long moldId;

    private Long defectCategoryId;
    private String issue;
    private String cause;
    private String solution;
    private String plan;
    private Boolean canRun;
    private Date reportedDate;
    private MultipartFile[] files;

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
