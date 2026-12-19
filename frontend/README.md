# 学生学业与选课管理系统 - 前端（Vue 3）

本目录为课题四“学生学业与选课管理系统”的前端工程，基于 **Vue 3 + Vite + Element Plus**，按 `docs/接口契约.md` 实现页面与接口调用。

## 技术栈

- Vue 3（script setup）
- Vite
- Element Plus（中文）
- axios（统一请求封装）
- vue-router（路由与角色守卫）
- Pinia（登录态）

## 目录结构（关键）

```
frontend/
  src/
    api/           # axios 封装与接口定义
    layouts/       # 主布局（侧边栏+顶栏）
    router/        # 路由表与权限守卫
    stores/        # Pinia（用户会话）
    styles/        # 全局样式
    views/         # 页面
      student/     # 学生端：选课/成绩单/预警
      teacher/     # 教师端：我的课程/成绩录入/排名
      admin/       # 管理员端：学生管理/课程管理/统计预警
```

## 环境要求

- Node.js 18+（建议 18/20 LTS）
- npm 9+

## 安装与启动

在 `frontend/` 目录下执行：

```bash
npm install
npm run dev
```

启动后访问：http://localhost:5173

## 后端地址与代理配置

开发环境已在 `vite.config.js` 中配置代理：

- 前端请求统一使用 `/api`
- 代理目标：`http://localhost:8080`（Spring Boot 默认端口）

如后端端口或地址不同，修改 `frontend/vite.config.js`：

```js
server: {
  proxy: {
    '/api': {
      target: 'http://localhost:8080', // 改成实际后端地址
      changeOrigin: true
    }
  }
}
```

修改后重启 `npm run dev`。

## 登录与角色路由

- 登录接口：`POST /api/auth/login`
- 登录成功后保存：`token / role / userId / name`（localStorage + Pinia）
- 请求头自动附带：`Authorization: Bearer <token>`
- `401` 自动清理登录态并跳转 `/login`

路由（按契约第 7 节）：

- `/login` 登录
- 学生（STUDENT）：`/student/courses`、`/student/transcript`、`/student/warning`
- 教师（TEACHER）：`/teacher/courses`、`/teacher/grade`、`/teacher/ranking`
- 管理员（ADMIN）：`/admin/students`、`/admin/courses`、`/admin/stat`

未登录访问受保护页面会跳转登录；角色不匹配会跳转无权限页。

## 构建

```bash
npm run build
npm run preview
```

## 对接说明

- 前端严格按 `docs/接口契约.md` 的路径与字段调用接口。
- 选课/退课/成绩录入等事务与业务校验由后端负责；前端对错误码（404/405/409/410/411/412/413 等）做中文提示。
- 后端未启动时页面会提示网络/请求失败，属正常现象；启动后端后刷新即可联调。

## 常见问题

1. **接口 404/跨域**：确认后端已启动且端口为 8080，或修改 `vite.config.js` 代理 target。
2. **登录后立刻 401**：检查后端 JWT 配置与 `/api/auth/me` 返回格式（需 `{code:0,data:{...}}`）。
3. **列表为空**：确认后端已初始化数据库并导入 seed 数据。
