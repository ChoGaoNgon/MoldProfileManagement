package vn.htmp.moldprofile.business.service.masterdata;

import vn.htmp.moldprofile.dto.masterdata.dxo.CreateMasterDataDxo;
import vn.htmp.moldprofile.dto.masterdata.dxo.UpdateMasterDataDxo;
import vn.htmp.moldprofile.dto.masterdata.response.MasterDataItem;

import java.util.List;

public interface MasterDataService {

    /**
     * Danh sách master_data active theo categoryCode, sort_order ASC rồi id ASC.
     */
    List<MasterDataItem> list(String categoryCode);

    /**
     * Tạo mới 1 entry trong category.
     * Ném 409 nếu trùng (categoryCode, label) active.
     */
    MasterDataItem create(String categoryCode, CreateMasterDataDxo dxo);

    /**
     * Cập nhật patch entry (chỉ field non-null trong dxo được đổi).
     * Ném 404 nếu entry không tồn tại hoặc đã xóa mềm trong category.
     */
    void update(String categoryCode, Long id, UpdateMasterDataDxo dxo);

    /**
     * Xóa mềm entry (del_flag = DELETED).
     * Ném 404 nếu không tìm thấy entry active trong category.
     */
    void delete(String categoryCode, Long id);
}
