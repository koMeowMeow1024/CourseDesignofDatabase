-- ============================================================
-- 课题四 索引补充脚本
-- Owner: SQL工程席位（T3 Code）
-- 说明：
-- 1. schema.sql 已创建的索引（勿重复）：
--    idx_enroll_student_sem (enrollment.student_id, semester)
--    idx_enroll_course      (enrollment.course_id)
--    idx_grade_enroll       (grade.enrollment_id)
--    idx_course_semester    (course.semester)
--    idx_course_teacher     (course.teacher_id)
--    idx_student_class      (student.class_id)
--    以及各主键/唯一键自带索引（student_no, course_code, username, uk_warning 等）
-- 2. 本脚本为高频查询补充索引，使用 information_schema 判断后动态创建，保证可重复执行。
-- 3. 若同名索引已存在，或已存在完全相同的列序列索引，则跳过（避免重复/冗余）。
-- ============================================================

USE student_course_system;

-- 辅助：按需创建索引的存储过程（执行完即删除）
DROP PROCEDURE IF EXISTS sp_create_index_if_missing;
DELIMITER $$
CREATE PROCEDURE sp_create_index_if_missing(
  IN p_table_name VARCHAR(64),
  IN p_index_name VARCHAR(64),
  IN p_index_def  VARCHAR(255)   -- 形如 `col1`, `col2`
)
BEGIN
  DECLARE v_cnt INT DEFAULT 0;
  DECLARE v_norm_def VARCHAR(255);

  -- 规范化目标列定义：去反引号/空格，便于与 information_schema 比较
  SET v_norm_def = REPLACE(REPLACE(REPLACE(p_index_def, '`', ''), ' ', ''), ',', ',');

  -- 1) 同名索引已存在则跳过
  SELECT COUNT(*) INTO v_cnt
    FROM information_schema.statistics
   WHERE table_schema = DATABASE()
     AND table_name = p_table_name
     AND index_name = p_index_name;

  -- 2) 已存在完全相同列序列的索引也跳过（避免冗余，如 student_no 已有唯一索引）
  IF v_cnt = 0 THEN
    SELECT COUNT(*) INTO v_cnt
      FROM (
        SELECT index_name,
               GROUP_CONCAT(column_name ORDER BY seq_in_index SEPARATOR ',') AS cols
          FROM information_schema.statistics
         WHERE table_schema = DATABASE()
           AND table_name = p_table_name
         GROUP BY index_name
      ) t
     WHERE t.cols = v_norm_def;
  END IF;

  IF v_cnt = 0 THEN
    SET @ddl = CONCAT('CREATE INDEX `', p_index_name, '` ON `', p_table_name, '` (', p_index_def, ')');
    PREPARE stmt FROM @ddl;
    EXECUTE stmt;
    DEALLOCATE PREPARE stmt;
  END IF;
END$$
DELIMITER ;

-- ------------------------------------------------------------
-- grade(score)：支撑成绩及格/不及格筛选、排名与预警统计
-- （sp_refresh_warning / 排名查询均按 score 过滤与排序）
-- ------------------------------------------------------------
CALL sp_create_index_if_missing('grade', 'idx_grade_score', '`score`');

-- ------------------------------------------------------------
-- student(student_no)：支撑按学号登录定位/查询学生
-- 说明：student_no 已有 UNIQUE 约束（同列索引），脚本会自动检测并跳过冗余创建。
-- ------------------------------------------------------------
CALL sp_create_index_if_missing('student', 'idx_student_no', '`student_no`');

-- ------------------------------------------------------------
-- course(course_code, semester)：支撑按课程代码+学期开课精确查询/后台筛选
-- 说明：course_code 有唯一索引、semester 有单列索引；本组合索引覆盖“按代码+学期”联合条件。
-- ------------------------------------------------------------
CALL sp_create_index_if_missing('course', 'idx_course_code_semester', '`course_code`, `semester`');

-- ------------------------------------------------------------
-- user_account(username, role)：支撑登录鉴权（按用户名取角色）与按角色管理
-- 说明：username 已有唯一索引；此组合索引覆盖“用户名+角色”条件查询。
-- ------------------------------------------------------------
CALL sp_create_index_if_missing('user_account', 'idx_user_username_role', '`username`, `role`');
-- 补充：管理员按角色/状态筛选账号列表
CALL sp_create_index_if_missing('user_account', 'idx_user_role_status', '`role`, `status`');

-- ------------------------------------------------------------
-- academic_warning(semester, warning_level)：支撑按学期/预警等级筛选预警名单
-- ------------------------------------------------------------
CALL sp_create_index_if_missing('academic_warning', 'idx_warning_semester_level', '`semester`, `warning_level`');

-- ------------------------------------------------------------
-- 额外补充：高频关联/筛选字段
-- ------------------------------------------------------------
-- enrollment(status, semester)：支撑按学期统计有效选课/退课
CALL sp_create_index_if_missing('enrollment', 'idx_enroll_status_semester', '`status`, `semester`');
-- grade(exam_time)：支撑按时间范围查询成绩录入记录
CALL sp_create_index_if_missing('grade', 'idx_grade_exam_time', '`exam_time`');
-- course(status, semester)：支撑选课大厅按学期展示“开课”课程
CALL sp_create_index_if_missing('course', 'idx_course_status_semester', '`status`, `semester`');
-- class_info(major_id)：支撑按专业查询班级（外键关联常用）
CALL sp_create_index_if_missing('class_info', 'idx_class_major', '`major_id`');

-- 清理辅助过程
DROP PROCEDURE IF EXISTS sp_create_index_if_missing;

-- 查看结果（可选手工执行）
-- SHOW INDEX FROM grade;
-- SHOW INDEX FROM student;
-- SHOW INDEX FROM course;
-- SHOW INDEX FROM user_account;
-- SHOW INDEX FROM academic_warning;
