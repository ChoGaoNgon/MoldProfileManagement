package vn.htmp.moldprofile.dto.document.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;
import vn.htmp.moldprofile.dto.common.REQUEST;
import vn.htmp.moldprofile.dto.document.dxo.CreateDocumentDxo;
import vn.htmp.moldprofile.framework.validation.annotation.RequiredNotBlank;

import java.lang.reflect.InvocationTargetException;

/**
 * Request tạo tài liệu mới (multipart) — bind name/category từ form field, file từ phần multipart cùng tên.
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

    @Schema(description = "File tài liệu (multipart)")
    @NotNull(message = "File bắt buộc")
    private MultipartFile file;

    @Override
    public CreateDocumentDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        CreateDocumentDxo dxo = new CreateDocumentDxo();
        // Trim tên giữ hành vi cũ (loại khoảng trắng thừa trước khi lưu).
        dxo.setName(this.name == null ? null : this.name.trim());
        dxo.setCategory(this.category);
        dxo.setFile(this.file);
        return dxo;
    }
}
