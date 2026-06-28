package vn.htmp.moldprofile.business.service.mold;

import com.github.pagehelper.Page;
import vn.htmp.moldprofile.dto.mold.dxo.MoldListDxo;
import vn.htmp.moldprofile.entity.generator.Mold;

public interface MoldService {

    Page<Mold> listMolds(MoldListDxo dxo);

    /** Chi tiết khuôn active; ném 404 nếu không tồn tại / đã xóa mềm. */
    Mold getMold(Long moldId);
}
