package {{groupId}}.business.service.admin;

import {{groupId}}.entity.generator.{{Entity}};

public interface {{Entity}}Service {

    // {{METHOD_BLOCK_INSERT_HERE}}
    // LLM: add method signatures for verbs being scaffolded.
    // One signature per verb:
    //
    //   {{Entity}} create{{Entity}}({{groupId}}.dto.admin.{{entity_snake}}.dxo.Create{{Entity}}Dxo dxo);
    //   {{Entity}} get{{Entity}}({{idType}} id);
    //   com.github.pagehelper.Page<{{Entity}}> list{{Entity}}({{groupId}}.dto.admin.{{entity_snake}}.dxo.List{{Entity}}Dxo dxo);
    //   {{Entity}} update{{Entity}}({{groupId}}.dto.admin.{{entity_snake}}.dxo.Update{{Entity}}Dxo dxo);
    //   void delete{{Entity}}({{idType}} id);
    //
    // After inserting, move long FQN imports to the import block above for readability.
}
