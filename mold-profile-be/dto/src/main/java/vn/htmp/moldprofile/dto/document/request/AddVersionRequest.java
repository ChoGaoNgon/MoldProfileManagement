package vn.htmp.moldprofile.dto.document.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;
import vn.htmp.moldprofile.dto.common.REQUEST;
import vn.htmp.moldprofile.dto.document.dxo.AddVersionDxo;

import java.lang.reflect.InvocationTargetException;

/**
 * Request thêm version mới cho tài liệu (multipart) — bind file + note từ form, documentId set từ path ở controller.
 */
@Data
public class AddVersionRequest extends REQUEST {

    @Schema(description = "File version mới (multipart)")
    @NotNull(message = "File bắt buộc")
    private MultipartFile file;

    @Schema(description = "Ghi chú về nội dung thay đổi (tuỳ chọn)")
    @Size(max = 2000)
    private String note;

    /** Gán từ @PathVariable ở controller — không validate qua jakarta. */
    @Schema(hidden = true)
    private Long documentId;

    @Override
    public AddVersionDxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        AddVersionDxo dxo = new AddVersionDxo();
        dxo.setDocumentId(this.documentId);
        dxo.setFile(this.file);
        dxo.setNote(this.note);
        return dxo;
    }
}
