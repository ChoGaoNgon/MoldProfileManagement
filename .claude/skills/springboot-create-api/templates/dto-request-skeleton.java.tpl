package {{groupId}}.dto.admin.{{entity_snake}}.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import {{groupId}}.dto.admin.{{entity_snake}}.dxo.{{Verb}}{{Entity}}Dxo;
import {{groupId}}.dto.common.REQUEST;
import lombok.Data;

import java.lang.reflect.InvocationTargetException;

@Data
public class {{Verb}}{{Entity}}Request extends REQUEST {

    // {{FIELDS_INSERT_HERE}}
    // LLM: insert validated fields per verb:
    //   - Create: all entity fields EXCEPT audit columns (createdAt/By, updatedAt/By, delFlag, id).
    //   - Update: id (path-bound but also set in Request) + Create fields.
    //   - Get/Delete: only id (typically passed via @PathVariable on controller, but if you mark
    //     the Request body for symmetry, expose id with @NotNull @Positive).
    //   - List: leave blank (extends PaginatedListRequest instead — use the list variant template).
    //
    // Validation rules:
    //   String  -> @NotBlank @Schema(description="...", example="...")
    //   Boxed   -> @NotNull  @Schema(description="...", example="...")
    //   id      -> @NotNull @Positive
    //
    // Example:
    // @Schema(description = "Username", example = "taro")
    // @NotBlank
    // private String username;
    //
    // @Schema(description = "Email", example = "taro@example.com")
    // @NotBlank
    // private String email;

    @Override
    public {{Verb}}{{Entity}}Dxo toDxo() throws IllegalAccessException, InstantiationException, InvocationTargetException {
        {{Verb}}{{Entity}}Dxo dxo = new {{Verb}}{{Entity}}Dxo();
        // {{ASSIGNMENTS_INSERT_HERE}}
        // LLM: dxo.setX(this.x) for each field.
        return dxo;
    }
}
