# point-management-sys schema migration management

Welcome!

This is an MyBatis Migration repository.  You can specify the repository
directory when running migrations using the --path=<repos-directory>
option.  The default path is the current working directory ("./").

The repository base directory contains three subdirectories as follows:

./drivers

Place your JDBC driver .jar or .zip files in this directory.  Upon running a
migration, the drivers will be dynamically loaded.

./environments

In the environments folder you will find .properties files that represent
your database instances.  By default a development.properties file is
created for you to configure your development time database properties.
You can also create test.properties and production.properties files.
The environment can be specified when running a migration by using
the --env=<environment> option (without the path or ".properties" part).

The default environment is "development".

Example:
```sh
$ mvn -Dmigration.env=production migration:status

```

---

## ⚠️ Windows (PowerShell) — đọc trước khi chạy

1. **Bọc tham số `-D...` trong nháy kép**, nếu không PowerShell chẻ nhầm token:
   - ❌ `mvn migration:status -Dmigration.env=local` → `Unknown lifecycle phase ".env=local"`
   - ✅ `mvn migration:status "-Dmigration.env=local"`
2. **Đặt timezone JVM hợp lệ.** Máy để TZ `Asia/Saigon` sẽ làm Postgres 16 báo `FATAL: invalid value for parameter "TimeZone"` (driver Postgres gửi timezone mặc định của JVM xuống server; `Asia/Saigon` không có trong tzdata của Postgres). Lưu ý: `?connectionTimeZone=...` trong URL **không có tác dụng** với Postgres (đó là tham số của MySQL). Cách xử lý:

   **Cách gọn nhất — kèm flag thẳng vào lệnh (cmd/PowerShell đều chạy, không cần set env):**

   ```sh
   mvn migration:status -Dmigration.env=local "-Duser.timezone=Asia/Ho_Chi_Minh"
   ```

   **Hoặc set `MAVEN_OPTS` 1 lần cho cả phiên** (plugin chạy trong JVM của Maven):

   ```powershell
   $env:JAVA_HOME='D:\dev-setup\jdk-21.0.10_windows-x64_bin\jdk-21.0.10'   # JDK 21 theo máy
   $env:MAVEN_OPTS='-Duser.timezone=Asia/Ho_Chi_Minh'
   cd mold-profile-be\mybatis-schema-migration
   mvn migration:status "-Dmigration.env=local"
   ```

   > Muốn hết phải nhớ flag/env trên mọi terminal: tạo `mold-profile-be/.mvn/jvm.config` chứa 1 dòng `-Duser.timezone=Asia/Ho_Chi_Minh` — Maven tự áp cho mọi lệnh `mvn` của project (commit vào repo, cả nhóm/CI cùng hưởng).

## Chạy local (path B — dùng migration tool dựng schema)

DB local phải **RỖNG** trước khi `migration:up` (đừng để docker init tự tạo schema — sẽ lỗi *"table already exists"*). Repo đã bỏ init-schema ở `docker/postgres/init/`, nên `docker compose up` chỉ tạo DB rỗng.

```powershell
# 1) DB rỗng (postgres + pgAdmin)
cd mold-profile-be\docker\postgres
docker compose down -v ; docker compose up -d

# 2) Dựng schema bằng migration (env=local đọc environments/local.properties)
cd ..\..\mybatis-schema-migration
$env:MAVEN_OPTS='-Duser.timezone=Asia/Ho_Chi_Minh'
mvn migration:up "-Dmigration.env=local"
mvn migration:status "-Dmigration.env=local"     # kỳ vọng: tất cả ...applied...

# 3) (tuỳ chọn) seed roles + dev users để test user thường (SUPERADMIN không cần)
Get-Content ..\docker\postgres\dev-seed.sql -Raw | docker exec -i pms-postgres psql -U postgres -d mold_profile
```

> Lưu ý: `Get-Content ... | docker exec -i` thay cho `psql < file` vì PowerShell 5.1 không hỗ trợ toán tử `<`.

./scripts

This directory contains your migration SQL files.  These are the files
that contain your DDL to both upgrade and downgrade your database
structure.  By default, the directory will contain the script to
create the changelog table, plus one empty "first" migration script.
To create a new migration script, use the "new" command.  To run
all pending migrations, use the "up" command.  To undo the last
migration applied, use the "down" command etc.

Command:
+ create the new script
```shell script
mvn migration:new -Dmigration.description=my_second_schema_migration
```

* apply migration to the database
    *  Local
    ```shell script
    $ mvn migration:up -Dmigration.env=local
    ```
    * development
    ```shell script
      $ mvn migration:up
    ```
  
    * staging
    ```shell script
    $ mvn migration:up -Dmigration.env=staging
    ```
      
    * production
    ```shell script
    $ mvn migration:up -Dmigration.env=production
    ```
  
* Revert migration to the database
    *  Local
    ```shell script
    $ mvn migration:down -Dmigration.env=local -Dmigration.down.steps=1
    ```
    * development
    ```shell script
    $ mvn migration:down -Dmigration.down.steps=1
    ```
    * staging
    ```shell script
    $ mvn migration:down -Dmigration.env=staging -Dmigration.down.steps=1
    ```
    
    * production
    ```shell script
    $ mvn migration:down -Dmigration.env=production -Dmigration.down.steps=1
    ```
* Check the current status of your database
    * Local
    ```shell script
    $ mvn migration:status -Dmigration.env=local
    ```
    * development
    ```shell script
    $ mvn migration:status
    ```
    * staging
    ```shell script
    $ mvn migration:status -Dmigration.env=staging
    ```
    * production
    ```shell script
    $ mvn migration:status -Dmigration.env=production 
    ```
 
 * Run pending
     * Local
     ```shell script
     $ mvn migration:pending -Dmigration.env=local
     ```
     * development
     ```shell script
     $ mvn migration:pending
     ```
     * staging
     ```shell script
     $ mvn migration:pending -Dmigration.env=staging
     ```
     * production
     ```shell script
     $ mvn migration:pending -Dmigration.env=production 
   
##### Note*: If database provider is MYSQL, let's set as bellow: 
```sh
send_full_script=false
```

For more information about commands and options, run the MyBatis
Migration script with the --help option.

Enjoy.
