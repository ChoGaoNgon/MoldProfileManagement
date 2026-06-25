# springboot-create-api — Reference

## Feature CRUD pattern (10 mục — copy gọn từ project `CLAUDE.md`)

1. **Module placement**: Service iface ở `business/business-interface/.../service/admin/`; impl ở `business/business-implementation/.../service/impl/admin/` (extends `AbstractBaseService`, `@Service @AllArgsConstructor`); controller ở `application/api/.../api/controller/admin/` (extends `AbstractBaseController`, `@RestController @AllArgsConstructor`).
2. **DTO layout** = `dto/admin/<entity_snake>/{request,dxo,response}/`. Multi-word entity → folder snake_case khớp tên bảng.
3. **Validate + REQUEST→DXO flow**: Controller dùng `bindingResultWithValidate(BindingResult, REQUEST, service::method)`. KHÔNG gọi service trực tiếp với REQUEST. List endpoint: REQUEST extends `PaginatedListRequest`, KHÔNG `@RequestParam` rời rạc.
4. **Endpoint path**: KHÔNG `@RequestMapping` ở class. Khai ở `endpoint.yml`. Controller dùng SpEL `@PostMapping(value = "${endpoint.admin.<entity>.<action>}")`.
5. **DB access trong service**: inject generated `<Entity>Mapper` + `<Entity>Criteria`. Pagination → `PageHelper.startPage().doSelectPage(() -> mapper.method(...))`. **CẤM** `JdbcTemplate`.
6. **OpenAPI**: `@Tag` ở class; `@Operation(summary=...)` mỗi method.
7. **`currentUserId`**: dùng `LoginInfo.fromContext().getUid()` TRỰC TIẾP trong service impl. CẤM truyền qua DXO/method param.
8. **Soft delete + literal constants**: `del_flag` → `EDeleteFlag.NOT_DELETED.getCode()`. Order-by → `<Entity>.Column.<field>.asc()`. String DB-code → enum prefix `E` ở `framework/enums/`. Regex → `ValidationPatterns`. i18n key → `MessageKeys`. Pagination → `Pagination.DEFAULT_PAGE_NUM`/`.MAX_PAGE_SIZE`.
9. **Exception handling**: `ServiceException(HttpStatus.X, message)`. KHÔNG catch generic `Exception`.
10. **Test convention**: integration test H2 PostgreSQL mode, KHÔNG mock; 1 file `<Entity>ControllerIntegrationTest.java` cover happy/400/403/409/404.

## Field subset rules

### Audit columns (LUÔN exclude khỏi mọi DTO)

`id`, `createdAt`, `createdBy`, `updatedAt`, `updatedBy`, `delFlag` (+ tên cụ thể trong entity: `createdUid`/`createdDt` nếu naming khác).

> Cách detect: list field từ entity Java; nếu tên match (case-insensitive) `created.*`, `updated.*`, `.*_uid`, `.*Dt`, `delFlag`, `is_delete*` → audit, exclude.

### Per verb

| Verb | Request | Response | id ở Request? |
|---|---|---|---|
| Create | tất cả - audit | id + (tất cả - delFlag) | KHÔNG |
| Get | chỉ id | tất cả - delFlag | path param `{id}` (separate from body) |
| List | (rỗng, extends `PaginatedListRequest`) | wrap `Page<<Entity>Response.Data>` + `PageMeta` | — |
| Update | id + Create fields | tất cả - delFlag | path param + body field |
| Delete | chỉ id | empty `{}` | path param |

### Validation default

- `String` (Create/Update body): `@RequiredNotBlank` (custom in framework) hoặc `@jakarta.validation.constraints.NotBlank`.
- Non-primitive non-String (Boxed `Integer`/`Long`/`BigDecimal`/`LocalDate`): `@NotNull`.
- `id` (path param): `@NotNull @Positive` (đặt trong REQUEST class hoặc method param với `@PathVariable`).
- List/Get/Delete: không thêm constraint ngoài id.

> User có thể thêm `@Size`/`@Email`/`@Pattern` tay sau scaffold — skill không inference.

## Template variables (substitute by LLM)

| Var | Source | Vd |
|---|---|---|
| `{{groupId}}` | đọc root `pom.xml` | `com.acme` |
| `{{groupPath}}` | groupId thay `.` → `/` | `com/acme` |
| `{{Entity}}` | PascalCase của api name | `Student`, `OrderItem` |
| `{{entity_snake}}` | snake_case (cho folder DTO + endpoint key) | `student`, `order_item` |
| `{{entity_kebab}}` | kebab-case (cho URL path) | `student`, `order-item` |
| `{{entity_camel}}` | camelCase (cho biến) | `student`, `orderItem` |
| `{{Verb}}` | bảng verb mapping | `Create`/`Get`/`List`/`Update`/`Delete` |
| `{{verb}}` | lower của Verb | `create`/`get`/`list`/`update`/`delete` |
| `{{action}}` | endpoint.yml key | `create`/`get`/`list`/`update`/`delete` |
| `{{HttpMethod}}` | annotation name | `Post`/`Get`/`Put`/`Delete` |
| `{{httpMethod}}` | upper cho MockMvc | `POST`/`GET`/`PUT`/`DELETE` |
| `{{idField}}` | tên primary key field (entity Java) | `userId`, `studentId` |
| `{{idType}}` | type của primary key | `Long` |
| `{{path_suffix}}` | tuỳ verb | `""` (create/list), `"/{userId}"` (get/update/delete) |
| `{{fields}}` | LLM sinh từ entity field subset | (lines) |
| `{{validation_imports}}` | imports cần thiết | `jakarta.validation.constraints.*`, `RequiredNotBlank` |

## Existing canonical reference (main branch)

Tham khảo trực tiếp nếu cần resolve ambiguity:

- Controller: `application/api/src/main/java/<groupPath>/api/controller/admin/UserController.java`
- Service iface: `business/business-interface/src/main/java/<groupPath>/business/service/admin/UserService.java`
- Service impl: `business/business-implementation/src/main/java/<groupPath>/business/service/impl/admin/UserServiceImpl.java`
- DTO: `dto/src/main/java/<groupPath>/dto/admin/user/{request,dxo,response}/`

> Lưu ý: `UserController` dùng `userId` (entity primary key tên thật) làm path param và `getById` action name. Skill này dùng `id` generic — sau scaffold user nên rename path param thành tên primary key thật (vd `studentId`) cho consistent.

## Verifying changes to this skill (manual smoke test)

```bash
# Trong project full-auth đã scaffold bằng springboot-create-project (auth=y):

# Step 1: tạo migration cho table students + chạy mybatis-generator
# (skill không tự làm; user manually)

# Step 2: invoke skill
# (Claude) POST student
# → expect: 5 file mới (Request/Dxo/Response/Service/Impl/Controller) + endpoint.yml entry + IntegrationTest skeleton
JAVA_HOME=... mvn -q -pl application/api -am compile

# Step 3: GET student single → expect Controller có method getStudent thêm vào, không tạo file Controller mới
# Step 4: GET student list → expect StudentListRequest extends PaginatedListRequest
# Step 5: re-run POST student → expect "all files exist" exit 0
```
