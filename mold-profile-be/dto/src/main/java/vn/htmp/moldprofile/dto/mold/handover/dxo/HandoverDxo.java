package vn.htmp.moldprofile.dto.mold.handover.dxo;

import lombok.Data;
import org.springframework.web.multipart.MultipartFile;
import vn.htmp.moldprofile.dto.common.DXO;
import vn.htmp.moldprofile.dto.common.PRM;

import java.util.Date;

@Data
public class HandoverDxo extends DXO {

    /** moldId set từ path param bởi controller (không đọc từ request body). */
    private Long moldId;

    private Date handoverDate;
    private String receiver;
    private String note;
    private MultipartFile[] files;

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
