package vn.htmp.moldprofile.dto.masterdata.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import vn.htmp.moldprofile.dto.common.REQUEST;
import vn.htmp.moldprofile.dto.masterdata.dxo.CreateMasterDataDxo;
import vn.htmp.moldprofile.framework.validation.annotation.RequiredNotBlank;

import java.lang.reflect.InvocationTargetException;

@Data
@EqualsAndHashCode(callSuper = false)
public class CreateMasterDataRequest extends REQUEST {

    @Schema(description = "Giá trị master data (unique trong category)", example = "Bản vẽ kỹ thuật")
    @RequiredNotBlank
    @Size(max = 255)
    private String value;

    @Schema(description = "Nhãn hiển thị (bỏ trống → dùng value)", example = "Bản vẽ kỹ thuật")
    @Size(max = 255)
    private String label;

    @Override
    public CreateMasterDataDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        CreateMasterDataDxo dxo = new CreateMasterDataDxo();
        dxo.setValue(this.value);
        dxo.setLabel(this.label);
        return dxo;
    }
}
