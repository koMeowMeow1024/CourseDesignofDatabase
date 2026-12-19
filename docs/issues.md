# 跨席位改动请求（issues）

> 规则：需要改别人 owner 的文件时，先在此登记问题与建议，由 owner 处理；主控负责最终合并。
> 格式：日期 | 提出人 | 涉及文件 | 问题/建议 | 状态

| 日期 | 提出人 | 涉及文件 | 问题与建议 | 状态 |
|---|---|---|---|---|
| 2026-12-17 | 主控 | `db/proc_trigger.sql` | 预警统计口径修正为“只统计已出成绩且不及格”，未出成绩不计入；已由主控直接修改 | 已解决 |
| 2026-12-17 | 主控 | `AGENTS.md` | 修订版分工表与旧所有权表冲突，已统一为第 2 节单一权威 | 已解决 |
| 2026-12-17 | 主控 | `tests/测试用例.md`、`tests/api_collection.md` | 用例中示例账号写作 `student1`/`teacher1`，seed 演示账号为 `student01`/`teacher01`；已统一为带前导零格式（共 7 处） | 已解决 |
| 2026-12-17 | 主控 | 全项目 55 个源文件 | 源文件带 UTF-8 BOM（\\ufeff），导致后端 javac 报“非法字符”编译失败、Vite 解析 package.json 失败、sqlglot 解析 SQL 失败；主控已统一去除全部 BOM，后端编译/前端构建重新验证 | 已解决 |
| 2026-12-17 | 主控 | `backend/pom.xml` | 本机 JDK 25，Spring Boot 3.2.5 默认 Lombok 1.18.30 不支持导致 getter 未生成、编译失败；最终配置为 `lombok.version=1.18.42` + `maven-compiler-plugin` 显式 `annotationProcessorPaths`；主控与后端席位各自添加的重复 version 属性已清理；`mvn compile` BUILD SUCCESS | 已解决 |
| 2026-12-17 | 主控 | `db/seed.sql` | 演示数据缺 409 满员、405 停开、413 时间冲突三类场景：10 门课全开课、容量远大于已选数、同时段课程无重叠；SQL 席位补齐（C009 容量 8 已满、C011 停开、C008 与 C005 同为周三 1-2 节），主控已在真实 MySQL 8.0 执行验证 | 已解决 |
| 2026-12-17 | 主控 | `backend/src/main/java/com/scms/service/GradeService.java` | 教师成绩录入页依赖 `/api/grade/ranking` 返回 `enrollmentId`，原排名 SQL 未返回该字段导致无法保存成绩；主控已在排名查询补 `e.enrollment_id AS enrollmentId` | 已解决 |
| 2026-12-17 | 主控 | `backend/src/test`（无）/ `db/seed.sql` | 真实 MySQL 8.0.46 执行 `seed.sql` 失败（真机实测，非静态推断）：① 第 133 行 `enrolled_count` 触发器对 83 号记录（C009 容量 8 已满）先 +1 触发 `chk_enrolled` 约束 3819；② 成绩表 `enrollment_id=10`、`21` 重复导致 `uk_grade_enroll` 1062，修正为 14(→C002, 教师1)、21(→C002, 教师1)；③ 名次表 2 条 `teacher_id` 与授课教师不一致（39 条改 4，62 条改 1）。修复后五份脚本按序全部执行成功 | 已解决 |
| 2026-12-17 | 主控 | `db/proc_trigger.sql` | 真实执行暴露 3 个缺陷：① `sp_enroll_course` 未校验课程学期，学生可用任意学期字符串绕过同学期学分/冲突判断（现按 `course_id+semester` 取行，不匹配返回 404）；② `v_capacity=0` 判断改为 `IS NULL`；③ `sp_refresh_warning` 原来任何失败学分（哪怕 1 分）都会生成预警，与需求“10 分黄色 / 20 分红色”不符，改为 `<10` 删除、`>=10` 写入；真实库逐一验证 404/405/409/410/411/412/413、退课释放、成绩录入刷新预警 | 已解决 |
| 2026-12-17 | 主控 | `backend/src/main/java/com/scms/service/GradeService.java`、`controller/GradeController.java` | 成绩录入页用 `/api/grade/ranking` 取名单，但排名查询 `JOIN grade` 只返回已出分学生，未出分学生根本不出现在名单里，第一次录分无从下手；新增可选参数 `includeUngraded=true`（教师页使用，未出分行 score/ranking 为 NULL，排在后面），默认仍只返回已出分排名；另补 `className`、`examType` 字段；`record()` 补“已选”状态校验（已退记录录分返回 404） | 已解决 |
| 2026-12-17 | 主控 | `backend/src/main/java/com/scms/service/StatService.java` | 学生端“我的预警”调用 `/api/stat/warnings` 被 403 拒绝（需求要求“学生看自己的”）；现在 STUDENT 按 token 中 ref_id 只返回自己的预警，忽略传入的 studentId，并补 `level/createTime/warningType` 字段供前端页面展示 | 已解决 |
| 2026-12-17 | 主控 | `backend/.../BasicController.java`、`BasicService.java` | 教师端“我的课程”用 `/api/basic/courses` 展示，后端未按当前教师过滤，会显示全部课程；现按当前教师身份强制只返回本人所授课程，支持 `semester` 过滤。另：管理员新增/编辑学生、课程时前端传 `M/F/ACTIVE/OPEN/CLOSED` 等英文值，数据库 ENUM 为中文，落库会报错；后端做了归一化兼容，前端同步改为中文值；删除有选课记录的学生由 500 改为 400 友好提示 | 已解决 |
| 2026-12-17 | 主控 | `frontend/src/views/**`（student/CoursesView、teacher/GradeView、RankingView、CoursesView、admin/StudentsView、CoursesView） | 前端与后端字段/值域不一致：① 选课页判断 `ENROLLED/DROPPED`，后端返回“已选/已退”，导致退课按钮永远禁用、状态显示英文；② 成绩录入页考试类型提交 `NORMAL/MAKEUP/RETAKE`，后端只收 期末/平时/补考/重修，必然 400；③ 各页面默认学期写死 `2025-2026-2`，与 seed 的 `2025-2026-1` 不符；④ 学生/课程管理下拉选项值域与数据库 ENUM 不一致；⑤ 排名页按行号显示名次，未用后端 `ranking`（同分并列不显示）。均已修正，`npm run build` 通过 | 已解决 |
| 2026-12-17 | 主控 | `backend/.../GlobalExceptionHandler.java` | 原 `Exception` 兜底只返回“系统错误”不落日志，排查困难；补 SLF4J 错误日志（只写服务端，不外泄） | 已解决 |
| 2026-12-17 | 主控 | `scripts/init-db.bat` | 密码为空时 `-p` 后接空会吞掉下一参数、且脚本缺少错误定位；改为 `MYSQLPW` 条件拼接、支持 `DB_PORT/DB_USERNAME`、LF 改 CRLF；在测试实例（端口 3399）实跑通过 | 已解决 |
| 2026-12-17 | 主控 | `docs/测试报告.md` | 补齐真实 MySQL 8.0.46 联调执行结果（数据库层过程测试 + 后端 48 项接口冒烟），未跑的前端页面点击项如实留“待测” | 已解决 |
| 2026-12-18 | 主控 | `frontend/src/api/request.js` | **真实浏览器实测发现**：请求拦截器 `config.headers.Authorization = Bearer ` 中 `Bearer` 未加引号/未拼 token，任何带 token 请求抛 `ReferenceError: Bearer is not defined`，登录后各页面列表全空；`vite build` 发现不了（构建不执行该表达式）。改为 `` `Bearer ${token}` `` 后无头 Edge 复测正常 | 已解决 |
| 2026-12-18 | 主控 | `frontend/src/views/teacher/RankingView.vue`、`student/TranscriptView.vue` | 考试类型兜底值写 `正常`，与业务值域（期末/平时/补考/重修）不一致，统一改 `-`；成绩单页前端 `calcGpa` 缺 `50–59 → 0.5` 档，与视图/数据库 `grade_point` 口径不一致，补上；成绩单搜索框占位学期示例改 `2025-2026-1` | 已解决 |
| 2026-12-18 | 主控 | `backend/.../AuthService.java`、`dto/UserInfoResponse.java`、`frontend/src/stores/user.js`、`docs/接口契约.md` | 登录返回的 `userId` 是 `user_account.user_id`（如 student07=13），业务主键是 `student_id`（7）；前端成绩单/预警把 `userId` 当 `studentId` 传，后端按 token ref 比对不一致返回 403，学生“我的成绩单”永远为空（student01 恰好 id 相同未暴露）。改为登录 `userId` 返回业务主键、`/auth/me` 增加 `refId`、前端 `fetchMe` 用 `refId` 覆盖，契约第 1 节同步说明 | 已解决 |
| 2026-12-18 | 主控 | `docs/测试报告.md` | 新增 4.2 UI 实测明细（46 项断言，学生 17 / 教师 11 / 管理员 18），TC-UI-01 由“待测”改为“通过”；缺陷表补 BUG-007/008/009；4.1 统计与 6.1 结论同步更新；如实标注无头脚本驱动而非人工肉眼、405/409/410 仅接口/数据库层验证 | 已解决 |

<!-- 新增问题请在上面表格追加一行，状态用：待处理 / 处理中 / 已解决 -->
