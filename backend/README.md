# 学生学业与选课管理系统 - 后端（Spring Boot）

本目录是课题四“学生学业与选课管理系统”的后端服务，基于已冻结的 `db/schema.sql`、`db/proc_trigger.sql`、`docs/接口契约.md` 实现。

## 技术栈

- Java 17
- Spring Boot 3.2.x
- Maven
- MyBatis-Plus + MySQL 8 驱动
- Spring Security + JWT（jjwt）
- Lombok、spring-boot-starter-validation

## 环境要求

- JDK 17+
- Maven 3.8+
- MySQL 8.x（本地默认 `localhost:3306`）

## 建库与初始化（必须按顺序）

在 MySQL 中按顺序执行项目根目录 `db/` 下脚本：

```sql
-- 1. 建库建表（含索引）
SOURCE D:/StudentAcademicandCourseManagementSystem/db/schema.sql;

-- 2. 存储过程与触发器（选课/退课/成绩录入事务）
SOURCE D:/StudentAcademicandCourseManagementSystem/db/proc_trigger.sql;

-- 3. 视图/索引/种子数据（由 SQL 席位提供，若存在则执行）
SOURCE D:/StudentAcademicandCourseManagementSystem/db/views.sql;
SOURCE D:/StudentAcademicandCourseManagementSystem/db/index.sql;
SOURCE D:/StudentAcademicandCourseManagementSystem/db/seed.sql;
```

> 注意：`schema.sql` 会 `DROP DATABASE IF EXISTS student_course_system;`，请勿在有重要数据的环境直接执行。

## 配置说明

配置文件：`src/main/resources/application.yml`

- 数据库：`jdbc:mysql://localhost:3306/student_course_system`
- 用户名：`${DB_USERNAME:root}`
- 密码：`${DB_PASSWORD:root}`（占位，建议通过环境变量注入，不要写真实密码）
- JWT 密钥：`${JWT_SECRET:...}`（演示默认值，生产请覆盖）
- 服务端口：`8080`

可通过环境变量覆盖：

```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="你的密码"
$env:JWT_SECRET="你的随机密钥"
```

## 启动命令

在 `backend/` 目录下：

```bash
# 编译
mvn clean package -DskipTests

# 运行
mvn spring-boot:run
```

或运行打包后的 jar：

```bash
java -jar target/student-course-management-system-1.0.0.jar
```

启动后接口基地址：`http://localhost:8080/api`

## 认证说明

- 登录：`POST /api/auth/login`，请求体 `{"username":"admin","password":"123456"}`
- 成功返回 JWT，后续请求头携带：`Authorization: Bearer <token>`
- 统一响应：`{"code":0,"message":"ok","data":...}`，错误时 `code != 0`

## 演示账号

- 管理员：`admin / 123456`
- 其他学生/教师账号以 `db/seed.sql` 为准（演示密码均为 `123456`，密码以 BCrypt 哈希存储在 `user_account.password_hash`）。

## 已实现接口

- 认证：`/api/auth/login`、`/api/auth/logout`、`/api/auth/me`
- 基础数据（ADMIN 维护，全角色可查询）：`/api/basic/departments|majors|classes|teachers|students|courses`（CRUD + 分页 `?page=1&size=10&keyword=`）
- 选课（STUDENT）：`/api/enrollment/enroll`、`/api/enrollment/drop`、`/api/enrollment/my`、`/api/enrollment/available`
- 成绩：`/api/grade/record`（TEACHER/ADMIN）、`/api/grade/transcript`（STUDENT本人/ADMIN）、`/api/grade/class`（TEACHER/ADMIN）、`/api/grade/ranking`（TEACHER/ADMIN）
- 统计：`/api/stat/overview`（ADMIN）、`/api/stat/enroll`（ADMIN/TEACHER）、`/api/stat/warnings`（ADMIN/TEACHER）

## 关键事务说明

选课/退课/成绩录入**不在 Java 中重复写业务校验**，而是通过 `JdbcTemplate` 调用数据库存储过程：

- `sp_enroll_course`：校验开课状态、容量、重复选课、先修课、学分上限、时间冲突；行锁防超卖
- `sp_drop_course`：退课并释放名额（触发器维护 `enrolled_count`）
- `sp_record_grade`：成绩录入/更新并刷新学业预警

存储过程 OUT 参数 `code/msg` 被映射为统一响应的 `code/message`（如 409 容量已满、410 重复选课、411 先修未通过、412 超学分上限、413 时间冲突）。

## 权限与越权防护

- STUDENT：只能选/退/查自己的选课与成绩；成绩单接口拒绝查询他人
- TEACHER：只能给自己所教课程录成绩、查看本课程排名/班级成绩/选课统计/预警（限定所教课学生）
- ADMIN：全部权限
- 密码使用 BCrypt 校验；登录失败 5 次锁定 10 分钟（内存计数，演示级）

## 目录结构

```
backend/
  pom.xml
  README.md
  src/main/java/com/scms/
    ScmsApplication.java
    common/        # 统一响应、异常、分页
    config/        # Security/CORS/MyBatis-Plus 配置
    security/      # JWT 工具、过滤器、当前用户
    entity/        # 10 张表实体
    mapper/        # MyBatis-Plus Mapper
    service/       # 业务服务（含存储过程调用）
    controller/    # REST 接口
    dto/           # 请求/响应 DTO
  src/main/resources/
    application.yml
```
