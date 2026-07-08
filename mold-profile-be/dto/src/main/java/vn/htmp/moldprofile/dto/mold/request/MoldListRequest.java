package vn.htmp.moldprofile.dto.mold.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.PaginatedListRequest;
import vn.htmp.moldprofile.dto.mold.dxo.MoldListDxo;

import java.lang.reflect.InvocationTargetException;

@Data
@EqualsAndHashCode(callSuper = true)
public class MoldListRequest extends PaginatedListRequest {

    @Schema(description = "Tìm theo mã/tên/model/khách hàng", example = "K_TEST")
    private String keyword;

    @Schema(description = "Lọc theo giai đoạn", example = "production")
    private String stage;

    @Schema(description = "Chỉ khuôn có mốc bị chậm")
    private Boolean delayed;

    @Override
    public MoldListDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        MoldListDxo dxo = new MoldListDxo();
        dxo.setPageNum(getPageNum());
        dxo.setPageSize(getPageSize());
        dxo.setKeyword(keyword);
        dxo.setStage(stage);
        dxo.setDelayed(delayed);
        return dxo;
    }
}
