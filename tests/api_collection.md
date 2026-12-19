# API 接口清单（可导入 Postman/Apifox 的整理版）

> 基线：`docs/接口契约.md`（v1 冻结）。  
> Base URL：`http://localhost:8080/api`（本地默认，按实际部署调整）  
> 认证：除登录外，请求头统一带 `Authorization: Bearer <token>`  
> 统一响应：`{"code":0,"message":"ok","data":...}`；错误时 `code != 0`

## 通用说明

### 通用请求头

| Header | 值 | 说明 |
|---|---|---|
| Content-Type | application/json | JSON 请求体 |
| Authorization | Bearer {{token}} | 登录后获取；登录接口不需要 |

### 通用分页参数（列表接口）

| 参数 | 类型 | 示例 | 说明 |
|---|---|---|---|
| page | int | 1 | 页码，从 1 开始 |
| size | int | 10 | 每页条数 |
| keyword | string | 张三 | 关键字（按接口支持情况） |

分页响应示例：

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "list": [],
    "total": 0,
    "page": 1,
    "size": 10
  }
}
```

---

## 1. 认证模块 `/api/auth`

### 1.1 登录

- Method: `POST`
- URL: `{{baseUrl}}/api/auth/login`
- Auth: 无
- 请求体：

```json
{
  "username": "student01",
  "password": "123456"
}
```

- 预期响应（成功）：

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "role": "STUDENT",
    "userId": 1,
    "name": "张三"
  }
}
```

- 失败示例（密码错误）：`code!=0`，`message` 提示用户名或密码错误；不返回 token。

### 1.2 登出

- Method: `POST`
- URL: `{{baseUrl}}/api/auth/logout`
- Auth: Bearer Token
- 请求体：无
- 预期响应：

```json
{
  "code": 0,
  "message": "ok",
  "data": null
}
```

### 1.3 当前用户

- Method: `GET`
- URL: `{{baseUrl}}/api/auth/me`
- Auth: Bearer Token
- 请求体：无
- 预期响应：

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "userId": 1,
    "username": "student01",
    "role": "STUDENT",
    "name": "张三"
  }
}
```

---

## 2. 基础数据模块 `/api/basic`

> ADMIN 维护；查询全角色可用（以接口契约为准）。列表接口支持 `?page=1&size=10&keyword=`。

### 2.1 院系列表

- Method: `GET`
- URL: `{{baseUrl}}/api/basic/departments`
- Auth: Bearer Token
- 预期响应：

```json
{
  "code": 0,
  "message": "ok",
  "data": [
    { "deptId": 1, "deptName": "计算机学院", "createdAt": "2025-09-01 00:00:00" }
  ]
}
```

### 2.2 专业 CRUD

| 操作 | Method | URL | 请求体示例 |
|---|---|---|---|
| 列表 | GET | `/api/basic/majors?page=1&size=10&keyword=` | 无 |
| 新增 | POST | `/api/basic/majors` | `{"majorId":null,"majorName":"软件工程","deptId":1}` |
| 修改 | PUT | `/api/basic/majors/{id}` | `{"majorId":1,"majorName":"软件工程","deptId":1}` |
| 删除 | DELETE | `/api/basic/majors/{id}` | 无 |

预期响应（新增/修改/删除成功）：

```json
{ "code": 0, "message": "ok", "data": null }
```

### 2.3 班级 CRUD

| 操作 | Method | URL | 请求体示例 |
|---|---|---|---|
| 列表 | GET | `/api/basic/classes?page=1&size=10&keyword=` | 无 |
| 新增 | POST | `/api/basic/classes` | `{"classId":null,"className":"软工2301","majorId":1,"gradeYear":2023,"headTeacherId":1}` |
| 修改 | PUT | `/api/basic/classes/{id}` | `{"classId":1,"className":"软工2301","majorId":1,"gradeYear":2023,"headTeacherId":1}` |
| 删除 | DELETE | `/api/basic/classes/{id}` | 无 |

### 2.4 教师 CRUD

| 操作 | Method | URL | 请求体示例 |
|---|---|---|---|
| 列表 | GET | `/api/basic/teachers?page=1&size=10&keyword=` | 无 |
| 新增 | POST | `/api/basic/teachers` | `{"teacherId":null,"teacherNo":"T001","name":"李老师","title":"副教授","deptId":1,"phone":"13800000000"}` |
| 修改 | PUT | `/api/basic/teachers/{id}` | `{"teacherId":1,"teacherNo":"T001","name":"李老师","title":"教授","deptId":1,"phone":"13800000000"}` |
| 删除 | DELETE | `/api/basic/teachers/{id}` | 无 |

### 2.5 学生 CRUD

| 操作 | Method | URL | 请求体示例 |
|---|---|---|---|
| 列表 | GET | `/api/basic/students?page=1&size=10&keyword=` | 无 |
| 新增 | POST | `/api/basic/students` | `{"studentId":null,"studentNo":"2023001","name":"张三","gender":"男","classId":1,"enrollYear":2023,"status":"在读"}` |
| 修改 | PUT | `/api/basic/students/{id}` | `{"studentId":1,"studentNo":"2023001","name":"张三","gender":"男","classId":1,"enrollYear":2023,"status":"在读"}` |
| 删除 | DELETE | `/api/basic/students/{id}` | 无 |

### 2.6 课程 CRUD（ADMIN）

| 操作 | Method | URL | 请求体示例 |
|---|---|---|---|
| 列表 | GET | `/api/basic/courses?page=1&size=10&keyword=` | 无 |
| 新增 | POST | `/api/basic/courses` | 见下方 JSON |
| 修改 | PUT | `/api/basic/courses/{id}` | 见下方 JSON |
| 删除 | DELETE | `/api/basic/courses/{id}` | 无 |

课程请求体示例：

```json
{
  "courseId": null,
  "courseCode": "CS101",
  "courseName": "数据库原理",
  "credit": 3.0,
  "classHours": 48,
  "semester": "2025-2026-1",
  "capacity": 60,
  "teacherId": 1,
  "prereqCourseId": null,
  "weekday": 1,
  "startSlot": 1,
  "endSlot": 2,
  "status": "开课"
}
```

预期响应（列表）：

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "list": [
      {
        "courseId": 1,
        "courseCode": "CS101",
        "courseName": "数据库原理",
        "credit": 3.0,
        "classHours": 48,
        "semester": "2025-2026-1",
        "capacity": 60,
        "enrolledCount": 12,
        "teacherId": 1,
        "prereqCourseId": null,
        "weekday": 1,
        "startSlot": 1,
        "endSlot": 2,
        "status": "开课"
      }
    ],
    "total": 1,
    "page": 1,
    "size": 10
  }
}
```

---

## 3. 选课模块 `/api/enrollment`（STUDENT）

### 3.1 选课

- Method: `POST`
- URL: `{{baseUrl}}/api/enrollment/enroll`
- Auth: Bearer Token（STUDENT）
- 请求体：

```json
{
  "courseId": 1,
  "semester": "2025-2026-1"
}
```

- 预期响应（成功）：

```json
{ "code": 0, "message": "ok", "data": null }
```

- 失败示例：

```json
{ "code": 409, "message": "容量已满", "data": null }
```

可预期错误码：`404` 资源不存在、`405` 课程未开设/停开、`409` 容量已满、`410` 重复选课、`411` 先修未通过、`412` 超过学分上限、`413` 时间冲突。

### 3.2 退课

- Method: `POST`
- URL: `{{baseUrl}}/api/enrollment/drop`
- Auth: Bearer Token（STUDENT）
- 请求体：

```json
{
  "enrollmentId": 1001
}
```

- 预期响应：

```json
{ "code": 0, "message": "ok", "data": null }
```

### 3.3 我的选课

- Method: `GET`
- URL: `{{baseUrl}}/api/enrollment/my?semester=2025-2026-1`
- Auth: Bearer Token（STUDENT）
- 预期响应：

```json
{
  "code": 0,
  "message": "ok",
  "data": [
    {
      "enrollmentId": 1001,
      "courseName": "数据库原理",
      "credit": 3.0,
      "status": "已选",
      "score": null
    }
  ]
}
```

### 3.4 可选课程

- Method: `GET`
- URL: `{{baseUrl}}/api/enrollment/available?semester=2025-2026-1`
- Auth: Bearer Token（STUDENT）
- 预期响应：

```json
{
  "code": 0,
  "message": "ok",
  "data": [
    {
      "courseId": 1,
      "courseName": "数据库原理",
      "credit": 3.0,
      "capacity": 60,
      "enrolledCount": 12,
      "teacherName": "李老师",
      "available": true
    }
  ]
}
```

---

## 4. 成绩模块 `/api/grade`

### 4.1 录入成绩

- Method: `POST`
- URL: `{{baseUrl}}/api/grade/record`
- Auth: Bearer Token（TEACHER/ADMIN）
- 请求体：

```json
{
  "enrollmentId": 1001,
  "score": 85.5,
  "examType": "期末"
}
```

- 预期响应（成功）：

```json
{ "code": 0, "message": "ok", "data": null }
```

- 失败示例：非本人课程返回 `403`；分数越界返回 `400`。

### 4.2 个人成绩单

- Method: `GET`
- URL: `{{baseUrl}}/api/grade/transcript?studentId=1&semester=2025-2026-1`
- Auth: Bearer Token（STUDENT 仅本人/ADMIN）
- 预期响应：

```json
{
  "code": 0,
  "message": "ok",
  "data": [
    {
      "studentId": 1,
      "studentName": "张三",
      "courseName": "数据库原理",
      "credit": 3.0,
      "score": 85.5,
      "examType": "期末",
      "semester": "2025-2026-1"
    }
  ]
}
```

### 4.3 班级成绩单

- Method: `GET`
- URL: `{{baseUrl}}/api/grade/class?classId=1&semester=2025-2026-1`
- Auth: Bearer Token（TEACHER/ADMIN）
- 预期响应（示例）：

```json
{
  "code": 0,
  "message": "ok",
  "data": [
    {
      "studentNo": "2023001",
      "studentName": "张三",
      "courseName": "数据库原理",
      "score": 85.5,
      "credit": 3.0
    }
  ]
}
```

### 4.4 课程排名

- Method: `GET`
- URL: `{{baseUrl}}/api/grade/ranking?courseId=1&semester=2025-2026-1`
- Auth: Bearer Token（TEACHER/ADMIN）
- 预期响应（示例）：

```json
{
  "code": 0,
  "message": "ok",
  "data": [
    {
      "rank": 1,
      "studentNo": "2023001",
      "studentName": "张三",
      "score": 95.0
    }
  ]
}
```

---

## 5. 统计与预警模块 `/api/stat`

### 5.1 总览

- Method: `GET`
- URL: `{{baseUrl}}/api/stat/overview`
- Auth: Bearer Token（ADMIN）
- 预期响应（示例）：

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "studentCount": 200,
    "courseCount": 35,
    "enrollmentCount": 860
  }
}
```

### 5.2 按课程选课统计

- Method: `GET`
- URL: `{{baseUrl}}/api/stat/enroll`
- Auth: Bearer Token（ADMIN/TEACHER）
- 预期响应（示例）：

```json
{
  "code": 0,
  "message": "ok",
  "data": [
    {
      "courseId": 1,
      "courseName": "数据库原理",
      "capacity": 60,
      "enrolledCount": 55,
      "rate": 0.9167
    }
  ]
}
```

### 5.3 学业预警名单

- Method: `GET`
- URL: `{{baseUrl}}/api/stat/warnings`
- Auth: Bearer Token（ADMIN/TEACHER（所教课学生））
- 预期响应（示例）：

```json
{
  "code": 0,
  "message": "ok",
  "data": [
    {
      "warningId": 1,
      "studentId": 1,
      "studentNo": "2023001",
      "studentName": "张三",
      "semester": "2025-2026-1",
      "failedCredits": 12.0,
      "thresholdCredits": 10.0,
      "warningLevel": "红色",
      "createTime": "2026-01-15 10:00:00"
    }
  ]
}
```

---

## 6. 错误码速查（用于断言）

| code | 含义 | 典型触发场景 |
|---:|---|---|
| 0 | 成功 | 正常请求 |
| 400 | 参数错误 | 成绩分数越界、必填字段缺失、格式错误 |
| 401 | 未登录/token失效 | 未带 token、token 过期 |
| 403 | 无权限 | 学生访问管理接口、教师录入非本人课程成绩 |
| 404 | 资源不存在 | 课程/选课记录不存在 |
| 405 | 课程未开设 | 选课时课程状态为停开 |
| 409 | 容量已满 | 选课时 enrolled_count >= capacity |
| 410 | 重复选课 | 同一学生同学期重复选同一课程 |
| 411 | 先修未通过 | 未满足先修课程要求 |
| 412 | 超过学分上限 | 选课后超过学期学分上限 |
| 413 | 时间冲突 | 与已选课程上课时间冲突 |
| 500 | 系统错误 | 服务端异常（需看日志定位） |

## Postman/Apifox 导入建议

1. 新建环境变量：`baseUrl=http://localhost:8080`，`token=<登录后填入>`。
2. 先调用“1.1 登录”获取 token，写入环境变量。
3. 集合级别设置 Header：`Authorization: Bearer {{token}}`（登录接口可单独覆盖为无鉴权）。
4. 按本文模块顺序建立文件夹：认证、基础数据、选课、成绩、统计预警。
5. 对异常场景（409/410/411/412/413/405/400/403）单独保存为“负例请求”，便于回归。
