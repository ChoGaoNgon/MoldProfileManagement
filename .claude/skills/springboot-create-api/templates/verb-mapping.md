# Verb mapping

| Method | Subtype | Verb | endpoint.yml key | URL pattern | Path param | Body | Service method |
|---|---|---|---|---|---|---|---|
| POST | — | `Create` | `create` | `/admin/{{entity_kebab}}` | — | `@RequestBody {{Verb}}{{Entity}}Request` | `create{{Entity}}({{Verb}}{{Entity}}Dxo dxo)` |
| GET | single | `Get` | `get` | `/admin/{{entity_kebab}}/{id}` | `{id}` (cast to `{{idType}}`) | — | `get{{Entity}}({{idType}} id)` |
| GET | list | `List` | `list` | `/admin/{{entity_kebab}}` | — | query string bind `{{Entity}}ListRequest` | `list{{Entity}}({{Entity}}ListDxo dxo)` returns `Page<{{Entity}}>` |
| PUT | — | `Update` | `update` | `/admin/{{entity_kebab}}/{id}` | `{id}` | `@RequestBody {{Verb}}{{Entity}}Request` | `update{{Entity}}({{Verb}}{{Entity}}Dxo dxo)` |
| DELETE | — | `Delete` | `delete` | `/admin/{{entity_kebab}}/{id}` | `{id}` | — | `delete{{Entity}}({{idType}} id)` (soft: set del_flag=1) |

## Note plurality

Spec convention: singular URL `/admin/<entity>`. Reference `UserController` ở repo trên main branch dùng plural `/admin/users`. Skill default theo spec (singular). Nếu user muốn plural → sửa `endpoint.yml` sau scaffold (chỉ 1 chỗ).

## Path param naming

Skill default dùng `{id}` generic. Nếu Entity primary key field tên khác (vd `userId`, `studentId`) → user nên rename `{id}` → `{<primaryKeyName>}` trong cả `endpoint.yml` và Controller `@PathVariable(...)` để consistent với existing `UserController`.
