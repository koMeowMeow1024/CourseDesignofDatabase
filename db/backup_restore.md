# 课题四 数据库备份与恢复方案

> 适用范围：`student_course_system`（MySQL 8.x，utf8mb4）  
> Owner：SQL工程席位（T3 Code）  
> 目标：满足课程设计“备份恢复方案”要求，可用于答辩演示。

## 1. 备份对象与原则

- 备份对象：整库（表结构 + 数据 + 触发器 + 存储过程 + 视图）。
- 字符集统一：`utf8mb4`（与 schema.sql 一致），避免中文乱码。
- 备份文件命名：`student_course_system_YYYYMMDD_HHmmss.sql`。
- 建议保留策略：日备份保留 7 天，周备份保留 4 周（按磁盘空间调整）。
- 备份前确认：MySQL 服务可用，当前用户具有 `SELECT/LOCK TABLES/SHOW VIEW/TRIGGER/EVENT` 等权限。

## 2. 整库备份（推荐）

### 2.1 Windows（PowerShell / CMD）

先设置变量（按本机实际修改）：

```powershell
$MySQLBin = "C:\Program Files\MySQL\MySQL Server 8.0\bin"
$User = "root"
$BackupDir = "D:\StudentAcademicandCourseManagementSystem\backups"
New-Item -ItemType Directory -Force -Path $BackupDir | Out-Null
$ts = Get-Date -Format "yyyyMMdd_HHmmss"
$File = Join-Path $BackupDir "student_course_system_$ts.sql"
```

执行整库备份（包含存储过程/触发器/事件）：

```powershell
& "$MySQLBin\mysqldump.exe" -u $User -p `
  --single-transaction `
  --routines --triggers --events `
  --set-gtid-purged=OFF `
  --default-character-set=utf8mb4 `
  --databases student_course_system `
  --result-file="$File"
```

参数说明：
- `--single-transaction`：InnoDB 一致性快照，备份时不阻塞业务读写。
- `--routines --triggers --events`：**必须**包含存储过程/触发器/事件（本项目依赖触发器与存储过程）。
- `--set-gtid-purged=OFF`：本地开发环境避免 GTID 相关告警/限制。
- `--default-character-set=utf8mb4`：保证中文与 emoji 等字符安全。
- `--databases`：备份中包含 `CREATE DATABASE/USE`，恢复更直接。

### 2.2 Linux / macOS

```bash
mkdir -p /data/backups/student_course_system
mysqldump -u root -p \
  --single-transaction \
  --routines --triggers --events \
  --set-gtid-purged=OFF \
  --default-character-set=utf8mb4 \
  --databases student_course_system \
  > /data/backups/student_course_system/student_course_system_$(date +%Y%m%d_%H%M%S).sql
```

## 3. 单表备份（按需）

当只需保护某张关键表（如选课/成绩）时使用。注意：单表备份**不包含**存储过程/触发器，恢复后需确认触发器仍在。

```powershell
# 备份单表（示例：enrollment）
& "$MySQLBin\mysqldump.exe" -u $User -p `
  --single-transaction --default-character-set=utf8mb4 `
  student_course_system enrollment `
  --result-file="$BackupDir\enrollment_$ts.sql"

# 备份多张表（示例：enrollment + grade）
& "$MySQLBin\mysqldump.exe" -u $User -p `
  --single-transaction --default-character-set=utf8mb4 `
  student_course_system enrollment grade `
  --result-file="$BackupDir\enrollment_grade_$ts.sql"
```

仅备份表结构（无数据）：

```powershell
& "$MySQLBin\mysqldump.exe" -u $User -p --no-data --routines --triggers --events `
  --default-character-set=utf8mb4 --databases student_course_system `
  --result-file="$BackupDir\student_course_system_schema_$ts.sql"
```

## 4. 恢复步骤

### 4.1 从整库备份恢复（推荐）

> 整库备份中已包含 `DROP/CREATE DATABASE`（使用 `--databases` 时）或可手动重建。

方式 A：命令行恢复（推荐）

```powershell
# Windows
& "$MySQLBin\mysql.exe" -u $User -p --default-character-set=utf8mb4 < "D:\...\student_course_system_20260101_120000.sql"
```

```bash
# Linux / macOS
mysql -u root -p --default-character-set=utf8mb4 < /data/backups/student_course_system/student_course_system_20260101_120000.sql
```

方式 B：MySQL 客户端内恢复

```sql
SOURCE D:/StudentAcademicandCourseManagementSystem/backups/student_course_system_20260101_120000.sql;
```

### 4.2 从单表备份恢复

```powershell
& "$MySQLBin\mysql.exe" -u $User -p --default-character-set=utf8mb4 student_course_system < "$BackupDir\enrollment_20260101_120000.sql"
```

恢复前若需要覆盖旧表，先在库内 `TRUNCATE` 或按外键依赖顺序处理（注意 `grade -> enrollment` 依赖）。

### 4.3 恢复后校验（必做）

```sql
USE student_course_system;

-- 1) 表是否齐全（应为10张）
SHOW TABLES;

-- 2) 触发器与存储过程是否存在
SHOW TRIGGERS;
SHOW PROCEDURE STATUS WHERE Db = 'student_course_system';

-- 3) 关键数据量抽查
SELECT COUNT(*) FROM student;
SELECT COUNT(*) FROM enrollment WHERE status='已选';
SELECT COUNT(*) FROM grade;

-- 4) enrolled_count 与实际已选数一致性（应返回空结果）
SELECT c.course_id, c.course_code, c.enrolled_count, COUNT(e.enrollment_id) AS actual_cnt
FROM course c
LEFT JOIN enrollment e ON e.course_id = c.course_id AND e.status = '已选'
GROUP BY c.course_id, c.course_code, c.enrolled_count
HAVING c.enrolled_count <> COUNT(e.enrollment_id);

-- 5) 视图可查询
SELECT * FROM v_course_ranking LIMIT 5;
SELECT * FROM v_warning_detail;
```

## 5. 定时备份

### 5.1 Windows 任务计划程序

1. 将下方“一键备份脚本”保存为 `D:\StudentAcademicandCourseManagementSystem\scripts\backup_db.ps1`。
2. 打开“任务计划程序” -> “创建基本任务”。
3. 触发器：每天 02:00（或答辩演示前手动运行）。
4. 操作：启动程序
   - 程序/脚本：`powershell.exe`
   - 参数：`-ExecutionPolicy Bypass -File "D:\StudentAcademicandCourseManagementSystem\scripts\backup_db.ps1"`
5. 完成后手动“立即运行”一次，确认 `backups/` 下生成 `.sql` 文件。

### 5.2 Linux crontab

```bash
# 每天凌晨2点整库备份
0 2 * * * /usr/bin/mysqldump -u root -p'你的密码' --single-transaction --routines --triggers --events --set-gtid-purged=OFF --default-character-set=utf8mb4 --databases student_course_system > /data/backups/student_course_system/student_course_system_$(date +\%Y\%m\%d_\%H\%M\%S).sql

# 每周日清理7天前备份
30 2 * * 0 find /data/backups/student_course_system -name "*.sql" -mtime +7 -delete
```

> 生产环境不要把明文密码写在 crontab；可使用 `~/.my.cnf`（chmod 600）配置 `[client]` 凭据。

## 6. 一键备份脚本（演示用）

建议保存为 `scripts/backup_db.ps1`（本脚本由部署/脚本席位落盘时可直接复用；此处给出可用内容）。

```powershell
# scripts/backup_db.ps1
# 用途：一键备份 student_course_system 整库（含触发器/存储过程/视图/事件）
$ErrorActionPreference = "Stop"

$MySQLBin  = "C:\Program Files\MySQL\MySQL Server 8.0\bin"   # 按本机修改
$User      = "root"                                            # 按本机修改
$DbName    = "student_course_system"
$BackupDir = "D:\StudentAcademicandCourseManagementSystem\backups"
$KeepDays  = 7

New-Item -ItemType Directory -Force -Path $BackupDir | Out-Null
$ts   = Get-Date -Format "yyyyMMdd_HHmmss"
$File = Join-Path $BackupDir "${DbName}_$ts.sql"

Write-Host "[backup] start -> $File"
& "$MySQLBin\mysqldump.exe" -u $User -p `
  --single-transaction `
  --routines --triggers --events `
  --set-gtid-purged=OFF `
  --default-character-set=utf8mb4 `
  --databases $DbName `
  --result-file="$File"

if ($LASTEXITCODE -ne 0) { throw "mysqldump failed with exit code $LASTEXITCODE" }

# 清理过期备份
Get-ChildItem -Path $BackupDir -Filter "${DbName}_*.sql" |
  Where-Object { $_.LastWriteTime -lt (Get-Date).AddDays(-$KeepDays) } |
  Remove-Item -Force

Write-Host "[backup] done. size=$((Get-Item $File).Length) bytes"
```

手动执行：

```powershell
powershell -ExecutionPolicy Bypass -File "D:\StudentAcademicandCourseManagementSystem\scripts\backup_db.ps1"
```

## 7. 注意事项

- **编码**：备份与恢复都显式指定 `--default-character-set=utf8mb4`，与建库字符集一致。
- **触发器/存储过程**：备份必须带 `--routines --triggers`，否则恢复后选课名额维护（`trg_enrollment_ai/au`）和选课/成绩事务过程（`sp_*`）会丢失。
- **一致性**：本项目为 InnoDB，使用 `--single-transaction` 获取一致快照；不要同时用 `--lock-tables`。
- **恢复风险**：整库恢复会覆盖现有库数据，演示前先确认目标环境。
- **密码安全**：不要把数据库密码写入仓库；命令行 `-p` 后不接密码可交互输入，或使用本机 `my.cnf`。
- **最小演示流程**：备份 -> 人为误删一条数据 -> 执行恢复 -> 运行第4.3节校验 SQL，证明恢复成功。
