package vn.htmp.moldprofile.dto.document.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;
import vn.htmp.moldprofile.dto.common.REQUEST;
import vn.htmp.moldprofile.dto.document.dxo.CreateDocumentDxo;
import vn.htmp.moldprofile.framework.validation.annotation.RequiredNotBlank;

import java.lang.reflect.InvocationTargetException;

/**
 * Request tạo tài liệu mới — fields text (không bao gồm file vì multipart).
 * File được gắn vào DXO ở controller sau khi bind.
 */
@Data
public class CreateDocumentRequest extends REQUEST {

    @Schema(description = "Tên tài liệu", example = "Quy trình vận hành khuôn A")
    @RequiredNotBlank
    @Size(max = 255)
    private String name;

    @Schema(description = "Phân loại tài liệu (tuỳ chọn)", example = "NMD")
    @Size(max = 100)
    private String category;

    @Override
    public CreateDocumentDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        CreateDocumentDxo dxo = new CreateDocumentDxo();
        dxo.setName(this.name);
        dxo.setCategory(this.category);
        return dxo;
    }
}
