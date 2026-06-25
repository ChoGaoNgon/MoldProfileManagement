package {{groupId}}.api.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import {{groupId}}.api.controller.AbstractBaseController;
import {{groupId}}.business.service.admin.{{Entity}}Service;
import {{groupId}}.entity.generator.{{Entity}};
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.InvocationTargetException;

@Tag(name = "{{Entity}}Controller", description = "{{Entity}} CRUD API")
@RestController
@AllArgsConstructor
public class {{Entity}}Controller extends AbstractBaseController {

    private final {{Entity}}Service {{entity_camel}}Service;

    // {{HANDLER_BLOCK_INSERT_HERE}}
    // LLM: insert handler method(s) for the current verb below this marker.
    // For each new verb, add ONE handler block following the verb mapping table.
    // Example handler templates:
    //
    // -- Create (POST) --
    // @Operation(summary = "Create a {{entity_camel}}")
    // @PostMapping(value = "${endpoint.admin.{{entity_snake}}.create}")
    // public ResponseEntity<Create{{Entity}}Response> create(
    //         @Valid @RequestBody Create{{Entity}}Request request, BindingResult bindingResult)
    //         throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
    //     {{Entity}} entity = ({{Entity}}) bindingResultWithValidate(bindingResult, request, {{entity_camel}}Service::create{{Entity}});
    //     return ResponseEntity.status(HttpStatus.OK).body(Create{{Entity}}Response.of(entity));
    // }
    //
    // -- Get single (GET /{id}) --
    // @Operation(summary = "Get a {{entity_camel}} by id")
    // @GetMapping(value = "${endpoint.admin.{{entity_snake}}.get}")
    // public ResponseEntity<Get{{Entity}}Response> get(@PathVariable("id") {{idType}} id) {
    //     return ResponseEntity.status(HttpStatus.OK).body(Get{{Entity}}Response.of({{entity_camel}}Service.get{{Entity}}(id)));
    // }
    //
    // -- List (GET) --
    // @Operation(summary = "List {{entity_camel}}s")
    // @GetMapping(value = "${endpoint.admin.{{entity_snake}}.list}")
    // @SuppressWarnings("unchecked")
    // public ResponseEntity<List{{Entity}}Response> list(
    //         @Valid List{{Entity}}Request request, BindingResult bindingResult)
    //         throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
    //     com.github.pagehelper.Page<{{Entity}}> page =
    //         (com.github.pagehelper.Page<{{Entity}}>) bindingResultWithValidate(bindingResult, request, {{entity_camel}}Service::list{{Entity}});
    //     return ResponseEntity.status(HttpStatus.OK).body(List{{Entity}}Response.of(page));
    // }
    //
    // -- Update (PUT /{id}) --
    // @Operation(summary = "Update a {{entity_camel}}")
    // @PutMapping(value = "${endpoint.admin.{{entity_snake}}.update}")
    // public ResponseEntity<Update{{Entity}}Response> update(
    //         @PathVariable("id") {{idType}} id,
    //         @Valid @RequestBody Update{{Entity}}Request request, BindingResult bindingResult)
    //         throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
    //     request.setId(id);
    //     {{Entity}} entity = ({{Entity}}) bindingResultWithValidate(bindingResult, request, {{entity_camel}}Service::update{{Entity}});
    //     return ResponseEntity.status(HttpStatus.OK).body(Update{{Entity}}Response.of(entity));
    // }
    //
    // -- Delete (DELETE /{id}) --
    // @Operation(summary = "Delete a {{entity_camel}}")
    // @DeleteMapping(value = "${endpoint.admin.{{entity_snake}}.delete}")
    // public ResponseEntity<Void> delete(@PathVariable("id") {{idType}} id) {
    //     {{entity_camel}}Service.delete{{Entity}}(id);
    //     return ResponseEntity.status(HttpStatus.OK).build();
    // }
}
