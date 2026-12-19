-- ============================================================
-- 课题四 关键事务：选课 / 退课 / 成绩录入 / 学业预警
-- Owner: 主控（koMeow）  |  冻结基线 v1
-- 说明：并发抢课用 SELECT ... FOR UPDATE 锁课程行；所有校验在事务内完成。
-- ============================================================

USE student_course_system;
DROP PROCEDURE IF EXISTS sp_enroll_course;
DROP PROCEDURE IF EXISTS sp_drop_course;
DROP PROCEDURE IF EXISTS sp_record_grade;
DROP PROCEDURE IF EXISTS sp_refresh_warning;
DROP TRIGGER IF EXISTS trg_enrollment_ai;
DROP TRIGGER IF EXISTS trg_enrollment_au;

DELIMITER $$

-- 触发器：新增已选记录 -> 课程占用数 +1
CREATE TRIGGER trg_enrollment_ai AFTER INSERT ON enrollment
FOR EACH ROW
BEGIN
  IF NEW.status = '已选' THEN
    UPDATE course SET enrolled_count = enrolled_count + 1 WHERE course_id = NEW.course_id;
  END IF;
END$$

-- 触发器：退选（已选->已退）-> 课程占用数 -1
CREATE TRIGGER trg_enrollment_au AFTER UPDATE ON enrollment
FOR EACH ROW
BEGIN
  IF OLD.status = '已选' AND NEW.status = '已退' THEN
    UPDATE course SET enrolled_count = GREATEST(enrolled_count - 1, 0) WHERE course_id = NEW.course_id;
  END IF;
END$$

-- 选课：校验 开课状态/容量/重复/先修/学分上限/时间冲突；锁课程行防超选
CREATE PROCEDURE sp_enroll_course(
  IN  p_student_id INT,
  IN  p_course_id  INT,
  IN  p_semester   VARCHAR(16),
  OUT p_code       INT,
  OUT p_msg        VARCHAR(255)
)
proc: BEGIN
  DECLARE v_capacity INT DEFAULT 0;
  DECLARE v_enrolled INT DEFAULT 0;
  DECLARE v_credit   DECIMAL(3,1) DEFAULT 0;
  DECLARE v_prereq   INT;
  DECLARE v_passed   INT DEFAULT 0;
  DECLARE v_credits_now DECIMAL(5,1) DEFAULT 0;
  DECLARE v_max_credit  DECIMAL(5,1) DEFAULT 25.0;
  DECLARE v_cnt INT DEFAULT 0;
  DECLARE v_course_status VARCHAR(10);

  DECLARE EXIT HANDLER FOR SQLEXCEPTION
  BEGIN
    ROLLBACK;
    SET p_code = 900; SET p_msg = '系统异常，已回滚';
  END;

  START TRANSACTION;

  SELECT capacity, enrolled_count, credit, prereq_course_id, status
    INTO v_capacity, v_enrolled, v_credit, v_prereq, v_course_status
    FROM course WHERE course_id = p_course_id AND semester = p_semester FOR UPDATE;

  -- 课程不存在（或与该学期不匹配）时 SELECT ... INTO 未命中，变量保持默认值 0 / NULL
  IF v_capacity = 0 THEN
    SET p_code = 404; SET p_msg = '课程不存在或不属于该学期'; ROLLBACK; LEAVE proc;
  END IF;
  IF v_course_status <> '开课' THEN
    SET p_code = 405; SET p_msg = '课程未开课'; ROLLBACK; LEAVE proc;
  END IF;
  IF v_enrolled >= v_capacity THEN
    SET p_code = 409; SET p_msg = '课程容量已满'; ROLLBACK; LEAVE proc;
  END IF;

  SELECT COUNT(*) INTO v_cnt FROM enrollment
   WHERE student_id = p_student_id AND course_id = p_course_id
     AND semester = p_semester AND status = '已选';
  IF v_cnt > 0 THEN
    SET p_code = 410; SET p_msg = '已选该课程'; ROLLBACK; LEAVE proc;
  END IF;

  IF v_prereq IS NOT NULL THEN
    SELECT COUNT(*) INTO v_passed
      FROM enrollment e JOIN grade g ON g.enrollment_id = e.enrollment_id
     WHERE e.student_id = p_student_id AND e.course_id = v_prereq AND g.score >= 60;
    IF v_passed = 0 THEN
      SET p_code = 411; SET p_msg = '先修课程未通过'; ROLLBACK; LEAVE proc;
    END IF;
  END IF;

  SELECT COALESCE(SUM(c.credit), 0) INTO v_credits_now
    FROM enrollment e JOIN course c ON e.course_id = c.course_id
   WHERE e.student_id = p_student_id AND e.semester = p_semester AND e.status = '已选';
  IF v_credits_now + v_credit > v_max_credit THEN
    SET p_code = 412; SET p_msg = '超过学分上限(25)'; ROLLBACK; LEAVE proc;
  END IF;

  -- 时间冲突：同星期、节次区间重叠
  SELECT COUNT(*) INTO v_cnt
    FROM enrollment e JOIN course c ON e.course_id = c.course_id
   WHERE e.student_id = p_student_id AND e.semester = p_semester AND e.status = '已选'
     AND c.weekday = (SELECT weekday FROM course WHERE course_id = p_course_id)
     AND c.start_slot < (SELECT end_slot   FROM course WHERE course_id = p_course_id)
     AND c.end_slot   > (SELECT start_slot FROM course WHERE course_id = p_course_id);
  IF v_cnt > 0 THEN
    SET p_code = 413; SET p_msg = '上课时间冲突'; ROLLBACK; LEAVE proc;
  END IF;

  INSERT INTO enrollment(student_id, course_id, semester, status)
    VALUES (p_student_id, p_course_id, p_semester, '已选');

  COMMIT;
  SET p_code = 0; SET p_msg = '选课成功';
END proc$$

-- 退课：事务内标记已退，名额由触发器释放
CREATE PROCEDURE sp_drop_course(
  IN  p_enrollment_id BIGINT,
  OUT p_code INT,
  OUT p_msg  VARCHAR(255)
)
BEGIN
  DECLARE v_cnt INT DEFAULT 0;
  DECLARE EXIT HANDLER FOR SQLEXCEPTION
  BEGIN
    ROLLBACK;
    SET p_code = 900; SET p_msg = '系统异常，已回滚';
  END;
  START TRANSACTION;
  SELECT COUNT(*) INTO v_cnt FROM enrollment WHERE enrollment_id = p_enrollment_id AND status = '已选';
  IF v_cnt = 0 THEN
    SET p_code = 404; SET p_msg = '选课记录不存在或已退';
  ELSE
    UPDATE enrollment SET status = '已退', drop_time = NOW() WHERE enrollment_id = p_enrollment_id;
    DELETE FROM grade WHERE enrollment_id = p_enrollment_id;
    SET p_code = 0; SET p_msg = '退课成功';
  END IF;
  COMMIT;
END$$

-- 成绩录入 + 同步刷新学业预警
CREATE PROCEDURE sp_record_grade(
  IN  p_enrollment_id BIGINT,
  IN  p_score DECIMAL(5,2),
  IN  p_exam_type ENUM('平时','期末','补考','重修'),
  IN  p_teacher_id INT,
  OUT p_code INT,
  OUT p_msg  VARCHAR(255)
)
BEGIN
  DECLARE v_student_id INT;
  DECLARE v_semester VARCHAR(16);
  DECLARE EXIT HANDLER FOR SQLEXCEPTION
  BEGIN
    ROLLBACK;
    SET p_code = 900; SET p_msg = '系统异常，已回滚';
  END;
  START TRANSACTION;
  SELECT student_id, semester INTO v_student_id, v_semester
    FROM enrollment WHERE enrollment_id = p_enrollment_id AND status = '已选';
  IF v_student_id IS NULL THEN
    SET p_code = 404; SET p_msg = '选课记录无效';
  ELSEIF p_score < 0 OR p_score > 100 THEN
    SET p_code = 400; SET p_msg = '分数须在0-100';
  ELSE
    INSERT INTO grade(enrollment_id, score, exam_type, teacher_id)
      VALUES (p_enrollment_id, p_score, p_exam_type, p_teacher_id)
      ON DUPLICATE KEY UPDATE score = VALUES(score), exam_type = VALUES(exam_type),
                             exam_time = NOW(), teacher_id = VALUES(teacher_id);
    CALL sp_refresh_warning(v_student_id, v_semester);
    SET p_code = 0; SET p_msg = '成绩录入成功';
  END IF;
  COMMIT;
END$$

-- 刷新学业预警：统计该生本学期不及格学分，阈值10为黄色、20为红色
CREATE PROCEDURE sp_refresh_warning(
  IN p_student_id INT,
  IN p_semester VARCHAR(16)
)
BEGIN
  DECLARE v_failed DECIMAL(5,1) DEFAULT 0;
  DECLARE v_level VARCHAR(10);
  -- 只统计已出成绩且不及格的学分；未出成绩不算“不及格”
  SELECT COALESCE(SUM(c.credit), 0) INTO v_failed
    FROM enrollment e
    JOIN course c ON e.course_id = c.course_id
    JOIN grade g ON g.enrollment_id = e.enrollment_id
   WHERE e.student_id = p_student_id AND e.semester = p_semester
     AND e.status = '已选' AND g.score < 60;

  -- 低于阈值（10 学分）不生成预警；达到阈值才写入，低于阈值则移除旧记录
  IF v_failed < 10 THEN
    DELETE FROM academic_warning WHERE student_id = p_student_id AND semester = p_semester;
  ELSE
    SET v_level = CASE WHEN v_failed >= 20 THEN '红色' ELSE '黄色' END;
    INSERT INTO academic_warning(student_id, semester, failed_credits, threshold_credits, warning_level)
      VALUES (p_student_id, p_semester, v_failed, 10.0, v_level)
      ON DUPLICATE KEY UPDATE failed_credits = VALUES(failed_credits),
                              warning_level = VALUES(warning_level), update_time = NOW();
  END IF;
END$$

DELIMITER ;
