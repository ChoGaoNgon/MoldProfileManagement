package vn.htmp.moldprofile.dto.mold.product.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import vn.htmp.moldprofile.dto.common.REQUEST;
import vn.htmp.moldprofile.dto.mold.product.dxo.AddProductDxo;

import java.lang.reflect.InvocationTargetException;

@Data
public class AddProductRequest extends REQUEST {

    @Schema(description = "Mã sản phẩm khuôn", example = "SP-001")
    @NotBlank
    @Size(max = 100)
    private String code;

    /** Set bởi controller từ path param {id} — không lấy từ request body. */
    @Schema(hidden = true)
    private Long moldId;

    @Override
    public AddProductDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        AddProductDxo dxo = new AddProductDxo();
        dxo.setMoldId(this.moldId);
        dxo.setCode(this.code);
        return dxo;
    }
}
