package {{groupId}}.dto.admin.{{entity_snake}}.dxo;

import {{groupId}}.dto.common.DXO;
import {{groupId}}.dto.common.PRM;
import {{groupId}}.entity.generator.{{Entity}};
import lombok.Data;

@Data
public class {{Verb}}{{Entity}}Dxo extends DXO {

    // {{FIELDS_INSERT_HERE}}
    // LLM: insert plain fields (same as Request, no annotations).
    // For Create/Update: id + business fields. For Get/Delete: id only.
    //
    // Example:
    // private {{idType}} id;
    // private String username;
    // private String email;

    /**
     * Convert this DXO to an {{Entity}} entity ready for INSERT/UPDATE.
     * LLM: keep only writeable columns (skip audit fields — AuditInterceptor handles them).
     */
    public {{Entity}} convertTo{{Entity}}() {
        {{Entity}} entity = new {{Entity}}();
        // {{ASSIGNMENTS_INSERT_HERE}}
        // entity.setUsername(getUsername()); etc.
        return entity;
    }

    @Override
    public <T extends PRM> T toPrm() {
        return null;
    }
}
