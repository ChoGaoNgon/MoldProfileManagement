package vn.htmp.moldprofile.dto.document.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;
import vn.htmp.moldprofile.dto.common.REQUEST;
import vn.htmp.moldprofile.dto.document.dxo.UpdateDocumentDxo;
import vn.htmp.moldprofile.framework.validation.annotation.RequiredNotBlank;

import java.lang.reflect.InvocationTargetException;

/**
 * Request cập nhật metadata tài liệu (tên + category).
 * documentId được set từ @PathVariable ở controller, không nằm trong JSON body.
 */
@Data
public class UpdateDocumentRequest extends REQUEST {

    /** Set bởi controller từ @PathVariable, không từ JSON body. */
    private Long documentId;

    @Schema(description = "Tên tài liệu mới", example = "Quy trình vận hành khuôn B")
    @RequiredNotBlank
    @Size(max = 255)
    private String name;

    @Schema(description = "Phân loại tài liệu (tuỳ chọn)", example = "MOLD")
    @Size(max = 100)
    private String category;

    @Override
    public UpdateDocumentDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        UpdateDocumentDxo dxo = new UpdateDocumentDxo();
        dxo.setDocumentId(this.documentId);
        dxo.setName(this.name);
        dxo.setCategory(this.category);
        return dxo;
    }
}
