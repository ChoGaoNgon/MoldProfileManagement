package vn.htmp.moldprofile.dto.repair.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.PaginatedListRequest;
import vn.htmp.moldprofile.dto.repair.dxo.RepairListDxo;

import java.lang.reflect.InvocationTargetException;

@Data
@EqualsAndHashCode(callSuper = true)
public class RepairListRequest extends PaginatedListRequest {

    @Schema(description = "Lọc theo trạng thái phiếu (open/in_progress/done)", example = "open")
    private String status;

    @Schema(description = "Tìm theo mã/tên khuôn", example = "K_TEST")
    private String keyword;

    @Override
    public RepairListDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        RepairListDxo dxo = new RepairListDxo();
        dxo.setPageNum(getPageNum());
        dxo.setPageSize(getPageSize());
        dxo.setStatus(status);
        dxo.setKeyword(keyword);
        return dxo;
    }
}
