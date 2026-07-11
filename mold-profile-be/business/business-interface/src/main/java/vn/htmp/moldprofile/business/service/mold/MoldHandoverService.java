package vn.htmp.moldprofile.business.service.mold;

import org.springframework.core.io.Resource;
import vn.htmp.moldprofile.dto.mold.handover.dxo.HandoverDxo;
import vn.htmp.moldprofile.dto.mold.handover.response.HandoverResponse;
import vn.htmp.moldprofile.entity.generator.FileEntity;

public interface MoldHandoverService {

    /** Ghi hồ sơ bàn giao khuôn mới (NMD) → MP + chuyển {@code molds.stage} sang production. */
    HandoverResponse.HandoverData handover(HandoverDxo dxo);

    /** Bản ghi bàn giao của khuôn — {@code data=null} nếu chưa bàn giao. */
    HandoverResponse getHandover(Long moldId);

    FileEntity handoverFile(Long fileId);

    Resource download(Long fileId);
}
