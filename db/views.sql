-- ============================================================
-- 课题四 业务视图
-- Owner: SQL工程席位（T3 Code）
-- 说明：基于冻结基线 schema.sql，不修改任何表结构
-- 初始化顺序：schema.sql -> proc_trigger.sql -> views.sql/index.sql -> seed.sql
-- ============================================================

USE student_course_system;

-- ------------------------------------------------------------
-- 1. 选课明细视图：支撑学生/管理员查看选课记录、教师查看选课名单
--    字段含义：enrollment_id选课记录ID, semester学期, enroll_status选课状态,
--    enroll_time选课时间, drop_time退课时间, student_no学号, student_name姓名,
--    class_name班级, course_code课程代码, course_name课程名称, credit学分,
--    teacher_name授课教师, score成绩, exam_type考试类型
-- ------------------------------------------------------------
DROP VIEW IF EXISTS v_enrollment_detail;
CREATE VIEW v_enrollment_detail AS
SELECT
  e.enrollment_id                                   AS enrollment_id,
  e.semester                                        AS semester,
  e.status                                          AS enroll_status,
  e.enroll_time                                     AS enroll_time,
  e.drop_time                                       AS drop_time,
  s.student_id                                      AS student_id,
  s.student_no                                      AS student_no,
  s.name                                            AS student_name,
  ci.class_name                                     AS class_name,
  c.course_id                                       AS course_id,
  c.course_code                                     AS course_code,
  c.course_name                                     AS course_name,
  c.credit                                          AS credit,
  c.class_hours                                     AS class_hours,
  c.weekday                                         AS weekday,
  c.start_slot                                      AS start_slot,
  c.end_slot                                        AS end_slot,
  t.teacher_id                                      AS teacher_id,
  t.teacher_no                                      AS teacher_no,
  t.name                                            AS teacher_name,
  g.score                                           AS score,
  g.exam_type                                       AS exam_type
FROM enrollment e
JOIN student s      ON s.student_id = e.student_id
JOIN class_info ci  ON ci.class_id = s.class_id
JOIN course c       ON c.course_id = e.course_id
JOIN teacher t      ON t.teacher_id = c.teacher_id
LEFT JOIN grade g   ON g.enrollment_id = e.enrollment_id;

-- ------------------------------------------------------------
-- 2. 学生成绩单视图：支撑学生查看个人成绩、教师/管理员查询成绩单
--    包含是否及格、绩点(简化: >=90->4.0,>=80->3.0,>=70->2.0,>=60->1.0,<60->0)
-- ------------------------------------------------------------
DROP VIEW IF EXISTS v_student_transcript;
CREATE VIEW v_student_transcript AS
SELECT
  s.student_id                                      AS student_id,
  s.student_no                                      AS student_no,
  s.name                                            AS student_name,
  ci.class_name                                     AS class_name,
  m.major_name                                      AS major_name,
  d.dept_name                                       AS dept_name,
  c.course_id                                       AS course_id,
  c.course_code                                     AS course_code,
  c.course_name                                     AS course_name,
  c.credit                                          AS credit,
  e.semester                                        AS semester,
  g.score                                           AS score,
  CASE WHEN g.score >= 60 THEN '是' ELSE '否' END    AS is_passed,
  CASE
    WHEN g.score >= 90 THEN 4.0
    WHEN g.score >= 80 THEN 3.0
    WHEN g.score >= 70 THEN 2.0
    WHEN g.score >= 60 THEN 1.0
    WHEN g.score IS NULL THEN NULL
    ELSE 0.0
  END                                               AS grade_point,
  g.usual_score                                     AS usual_score,
  g.final_score                                     AS final_score,
  c.usual_weight                                    AS usual_weight,
  c.final_weight                                    AS final_weight,
  g.exam_type                                       AS exam_type,
  g.exam_time                                       AS exam_time,
  t.name                                            AS teacher_name
FROM enrollment e
JOIN student s      ON s.student_id = e.student_id
JOIN class_info ci  ON ci.class_id = s.class_id
JOIN major m        ON m.major_id = ci.major_id
JOIN department d   ON d.dept_id = m.dept_id
JOIN course c       ON c.course_id = e.course_id
JOIN teacher t      ON t.teacher_id = c.teacher_id
LEFT JOIN grade g   ON g.enrollment_id = e.enrollment_id
WHERE e.status = '已选';

-- ------------------------------------------------------------
-- 3. 课程排名视图：支撑按课程查看成绩排名（窗口函数 RANK）
--    仅统计已出成绩的已选记录
-- ------------------------------------------------------------
DROP VIEW IF EXISTS v_course_ranking;
CREATE VIEW v_course_ranking AS
SELECT
  t.course_id                                       AS course_id,
  t.course_code                                     AS course_code,
  t.course_name                                     AS course_name,
  t.semester                                        AS semester,
  t.teacher_name                                    AS teacher_name,
  t.student_id                                      AS student_id,
  t.student_no                                      AS student_no,
  t.student_name                                    AS student_name,
  t.class_name                                      AS class_name,
  t.score                                           AS score,
  RANK() OVER (PARTITION BY t.course_id, t.semester ORDER BY t.score DESC) AS score_rank,
  t.course_avg                                      AS course_avg,
  t.enrolled_count                                  AS enrolled_count
FROM (
  SELECT
    c.course_id,
    c.course_code,
    c.course_name,
    e.semester,
    te.name                                         AS teacher_name,
    s.student_id,
    s.student_no,
    s.name                                          AS student_name,
    ci.class_name,
    g.score,
    ROUND(AVG(g.score) OVER (PARTITION BY c.course_id, e.semester), 2) AS course_avg,
    COUNT(g.grade_id) OVER (PARTITION BY c.course_id, e.semester)       AS enrolled_count
  FROM enrollment e
  JOIN student s      ON s.student_id = e.student_id
  JOIN class_info ci  ON ci.class_id = s.class_id
  JOIN course c       ON c.course_id = e.course_id
  JOIN teacher te     ON te.teacher_id = c.teacher_id
  JOIN grade g        ON g.enrollment_id = e.enrollment_id
  WHERE e.status = '已选'
) t;

-- ------------------------------------------------------------
-- 4. 班级成绩汇总视图：支撑按班级/课程统计平均分、及格率
-- ------------------------------------------------------------
DROP VIEW IF EXISTS v_class_grade_summary;
CREATE VIEW v_class_grade_summary AS
SELECT
  ci.class_id                                       AS class_id,
  ci.class_name                                     AS class_name,
  ci.grade_year                                     AS grade_year,
  m.major_name                                      AS major_name,
  d.dept_name                                       AS dept_name,
  c.course_id                                       AS course_id,
  c.course_code                                     AS course_code,
  c.course_name                                     AS course_name,
  e.semester                                        AS semester,
  te.name                                           AS teacher_name,
  COUNT(DISTINCT e.student_id)                      AS student_count,
  COUNT(g.grade_id)                                 AS graded_count,
  ROUND(AVG(g.score), 2)                            AS avg_score,
  MAX(g.score)                                      AS max_score,
  MIN(g.score)                                      AS min_score,
  SUM(CASE WHEN g.score >= 60 THEN 1 ELSE 0 END)  AS pass_count,
  ROUND(
    CASE WHEN COUNT(g.grade_id) = 0 THEN 0
         ELSE SUM(CASE WHEN g.score >= 60 THEN 1 ELSE 0 END) * 100.0 / COUNT(g.grade_id)
    END, 2
  )                                                 AS pass_rate_pct
FROM enrollment e
JOIN student s      ON s.student_id = e.student_id
JOIN class_info ci  ON ci.class_id = s.class_id
JOIN major m        ON m.major_id = ci.major_id
JOIN department d   ON d.dept_id = m.dept_id
JOIN course c       ON c.course_id = e.course_id
JOIN teacher te     ON te.teacher_id = c.teacher_id
LEFT JOIN grade g   ON g.enrollment_id = e.enrollment_id
WHERE e.status = '已选'
GROUP BY
  ci.class_id, ci.class_name, ci.grade_year,
  m.major_name, d.dept_name,
  c.course_id, c.course_code, c.course_name,
  e.semester, te.name;

-- ------------------------------------------------------------
-- 5. 学业预警明细视图：支撑管理员/辅导员查看预警名单与明细
-- ------------------------------------------------------------
DROP VIEW IF EXISTS v_warning_detail;
CREATE VIEW v_warning_detail AS
SELECT
  w.warning_id                                      AS warning_id,
  w.semester                                        AS semester,
  w.failed_credits                                  AS failed_credits,
  w.threshold_credits                               AS threshold_credits,
  w.warning_level                                   AS warning_level,
  w.create_time                                     AS warning_time,
  s.student_id                                      AS student_id,
  s.student_no                                      AS student_no,
  s.name                                            AS student_name,
  s.status                                          AS student_status,
  ci.class_name                                     AS class_name,
  ci.grade_year                                     AS grade_year,
  m.major_name                                      AS major_name,
  d.dept_name                                       AS dept_name
FROM academic_warning w
JOIN student s      ON s.student_id = w.student_id
JOIN class_info ci  ON ci.class_id = s.class_id
JOIN major m        ON m.major_id = ci.major_id
JOIN department d   ON d.dept_id = m.dept_id;

-- ------------------------------------------------------------
-- 6. (附加) 学生学期学分汇总视图：支撑学分上限/已修学分查询
-- ------------------------------------------------------------
DROP VIEW IF EXISTS v_student_semester_credit;
CREATE VIEW v_student_semester_credit AS
SELECT
  s.student_id                                      AS student_id,
  s.student_no                                      AS student_no,
  s.name                                            AS student_name,
  e.semester                                        AS semester,
  SUM(CASE WHEN e.status = '已选' THEN c.credit ELSE 0 END) AS enrolled_credits,
  SUM(CASE WHEN e.status = '已选' AND g.score >= 60 THEN c.credit ELSE 0 END) AS passed_credits,
  SUM(CASE WHEN e.status = '已选' AND g.score < 60 THEN c.credit ELSE 0 END)  AS failed_credits
FROM enrollment e
JOIN student s  ON s.student_id = e.student_id
JOIN course c   ON c.course_id = e.course_id
LEFT JOIN grade g ON g.enrollment_id = e.enrollment_id
GROUP BY s.student_id, s.student_no, s.name, e.semester;
