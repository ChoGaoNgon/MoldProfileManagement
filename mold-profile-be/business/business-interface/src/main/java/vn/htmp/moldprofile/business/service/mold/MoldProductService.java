package vn.htmp.moldprofile.business.service.mold;

import vn.htmp.moldprofile.dto.mold.product.dxo.AddProductDxo;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface MoldProductService {

    /**
     * Trả danh sách mã sản phẩm active của khuôn, sắp xếp theo code ASC.
     * Không ném 404 khi khuôn không có sản phẩm — trả list rỗng.
     */
    List<String> listCodes(Long moldId);

    /**
     * Thêm mã sản phẩm vào khuôn.
     * Ném 404 nếu khuôn không tồn tại; 409 nếu code đã active trên khuôn này.
     * Trả null — dùng làm Function<DXO, ?> trong bindingResultWithValidate.
     */
    Object addCode(AddProductDxo dxo);

    /**
     * Xóa mềm mã sản phẩm khỏi khuôn (del_flag = DELETED).
     * Ném 404 nếu không tìm thấy row active (moldId + code).
     */
    void removeCode(Long moldId, String code);

    /**
     * Batch: mã SP active gộp theo moldId (Map moldId -> [codes] sắp theo code).
     * moldIds rỗng → trả map rỗng (KHÔNG chạy IN () lỗi cú pháp).
     */
    Map<Long, List<String>> listCodesByMoldIds(Collection<Long> moldIds);
}
