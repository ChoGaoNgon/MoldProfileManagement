package {{groupId}}.dto.admin.{{entity_snake}}.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import {{groupId}}.dto.common.RESPONSE;
import {{groupId}}.entity.generator.{{Entity}};
import lombok.Data;

@Data
public class {{Verb}}{{Entity}}Response extends RESPONSE {

    @JsonProperty("data")
    private {{Entity}}Data data;

    public static {{Verb}}{{Entity}}Response of({{Entity}} entity) {
        {{Verb}}{{Entity}}Response response = new {{Verb}}{{Entity}}Response();
        response.setData({{Entity}}Data.of(entity));
        return response;
    }

    @Schema(name = "{{Verb}}{{Entity}}Response.Data")
    @Data
    public static class {{Entity}}Data {

        // {{FIELDS_INSERT_HERE}}
        // LLM: insert response fields per verb:
        //   - Create/Get/Update: id + all entity fields EXCEPT delFlag.
        //   - Delete: empty data; consider returning Void/empty {} instead.
        //
        // Example:
        // private Long id;
        // private String username;
        // private String email;

        public static {{Entity}}Data of({{Entity}} entity) {
            {{Entity}}Data d = new {{Entity}}Data();
            // {{ASSIGNMENTS_INSERT_HERE}}
            // d.setId(entity.get{{IdField}}()); d.setUsername(entity.getUsername()); etc.
            return d;
        }
    }
}
