# 学生学业与选课管理系统（课题四）

数据库原理课程设计（2026 版）项目。技术栈：**Vue 3 + Spring Boot + MySQL 8.x**。

## 目录

| 目录 | 内容 |
|---|---|
| `db/` | 数据库脚本：建表、存储过程/触发器、视图、索引、演示数据、备份方案 |
| `backend/` | Spring Boot 后端（按接口契约实现） |
| `frontend/` | Vue 3 前端（按接口契约实现） |
| `docs/` | 需求规格、接口契约、数据库设计、测试报告、答辩稿、AI 使用记录 |
| `tests/` | 测试用例与接口集合 |
| `scripts/` | 一键初始化/启动脚本（`.bat`）与演示流程 |
| `slides/` | 答辩 PPT 素材 |

## 协作与规则

核心规则：**先冻结需求/数据库/接口，再并行开发**；一个文件只有一个 owner；关键事务由主控兜底；AI 使用如实记录。

## 快速开始

1. 安装 MySQL 8.x（本机已装 8.0.46 服务），账号默认 `root`，密码不要写进仓库。
2. 初始化数据库（三选一）：
   - 直接双击/运行 `scripts\init-db.bat`，按提示输入 root 密码。脚本会按 `schema.sql → proc_trigger.sql → views.sql → index.sql → seed.sql` 顺序执行，并自动建库 `student_course_system`。
   - 或在 Navicat / MySQL 命令行里按同样顺序手动执行这五个文件（`schema.sql` 会 `DROP DATABASE IF EXISTS`，有重要数据时勿直接跑）。
   - 想换端口/用户名：先设环境变量 `DB_PORT`、`DB_USERNAME`。
3. 启动后端：双击 `scripts\start-backend.bat`，或 `cd backend && mvn spring-boot:run`（默认端口 8080；数据库密码可用环境变量 `DB_PASSWORD` 传入；数据库地址在 `backend/src/main/resources/application.yml`）。
4. 启动前端：双击 `scripts\start-frontend.bat`，或 `cd frontend && npm install && npm run dev`，浏览器打开 `http://localhost:5173`（Vite 已把 `/api` 代理到 8080）。
5. 演示账号：管理员 `admin`；教师 `teacher01`~`teacher05`；学生 `student01`~`student20`；密码统一 `123456`。

> 演示路线见 `scripts/演示流程.md`；接口与字段以 `docs/接口契约.md` 为准。

## 交付物清单

- [x] 需求规格说明 `docs/需求规格说明.md`
- [x] 接口契约 `docs/接口契约.md`
- [x] 数据库建表与关键事务 `db/schema.sql`、`db/proc_trigger.sql`
- [x] 视图/索引/演示数据/备份方案 `db/views.sql`、`db/index.sql`、`db/seed.sql`、`db/backup_restore.md`
- [x] 后端实现 `backend/`（`mvn package` 通过，连真实 MySQL 8.0.46 接口冒烟 47/48 通过）
- [x] 前端实现 `frontend/`（`npm run build` 通过）
- [x] 测试用例与报告/答辩稿 `tests/`、`docs/测试报告.md`、`docs/答辩稿.md`
- [x] 一键脚本与答辩演示流程 `scripts/`、`slides/PPT大纲.md`
- [x] 集成验收：数据库脚本 + 后端接口 + 无头 Edge 页面实测（TC-UI-01，46 项 UI 断言全通过）

## 状态

四席代码已全部落盘；主控完成编译/构建验证、BOM 清理、JDK/Lombok 兼容修复、越权与接口字段核对，并在临时空白 MySQL 8.0.46 实例上执行五份数据库脚本、启动后端做了接口冒烟；随后用无头 Edge（playwright-core 驱动）按学生/教师/管理员三个角色把 9 个页面真实点了一遍，又发现并修复 3 个静态审查漏掉的缺陷（请求拦截器 Bearer 拼写、排名/成绩单字段细节、登录 userId 与业务主键不一致致学生成绩单 403）。结果见 `docs/测试报告.md`（含 4.2 UI 实测明细），问题记录见 `docs/issues.md`（BUG-001～009）。仍建议正式演示前按 `scripts/演示流程.md` 在可见浏览器里快速点一遍确认观感。
