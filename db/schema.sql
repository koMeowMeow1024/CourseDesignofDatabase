-- ============================================================
-- 学生学业与选课管理系统（课题四） 建库建表 DDL
-- MySQL 8.x / utf8mb4 / InnoDB
-- Owner: 主控（koMeow）  |  冻结基线 v1  |  未经主控审查不得改动
-- 初始化顺序: schema.sql -> proc_trigger.sql -> views.sql/index.sql -> seed.sql
-- ============================================================

DROP DATABASE IF EXISTS student_course_system;
CREATE DATABASE student_course_system
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
USE student_course_system;

-- 1. 院系
CREATE TABLE department (
  dept_id    INT AUTO_INCREMENT PRIMARY KEY,
  dept_name  VARCHAR(64) NOT NULL UNIQUE,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB COMMENT='院系';

-- 2. 专业
CREATE TABLE major (
  major_id   INT AUTO_INCREMENT PRIMARY KEY,
  major_name VARCHAR(64) NOT NULL,
  dept_id    INT NOT NULL,
  UNIQUE KEY uk_major_dept (major_name, dept_id),
  CONSTRAINT fk_major_dept FOREIGN KEY (dept_id) REFERENCES department(dept_id)
) ENGINE=InnoDB COMMENT='专业';

-- 3. 教师
CREATE TABLE teacher (
  teacher_id  INT AUTO_INCREMENT PRIMARY KEY,
  teacher_no  VARCHAR(32) NOT NULL UNIQUE,
  name        VARCHAR(32) NOT NULL,
  title       VARCHAR(32) DEFAULT NULL,
  dept_id     INT NOT NULL,
  phone       VARCHAR(20) DEFAULT NULL,
  CONSTRAINT fk_teacher_dept FOREIGN KEY (dept_id) REFERENCES department(dept_id)
) ENGINE=InnoDB COMMENT='教师';

-- 4. 班级
CREATE TABLE class_info (
  class_id        INT AUTO_INCREMENT PRIMARY KEY,
  class_name      VARCHAR(64) NOT NULL,
  major_id        INT NOT NULL,
  grade_year      SMALLINT NOT NULL COMMENT '入学年级',
  head_teacher_id INT NULL,
  UNIQUE KEY uk_class (class_name, grade_year),
  CONSTRAINT fk_class_major   FOREIGN KEY (major_id) REFERENCES major(major_id),
  CONSTRAINT fk_class_head    FOREIGN KEY (head_teacher_id) REFERENCES teacher(teacher_id)
) ENGINE=InnoDB COMMENT='班级';

-- 5. 学生
CREATE TABLE student (
  student_id  INT AUTO_INCREMENT PRIMARY KEY,
  student_no  VARCHAR(32) NOT NULL UNIQUE,
  name        VARCHAR(32) NOT NULL,
  gender      ENUM('男','女') NOT NULL DEFAULT '男',
  class_id    INT NOT NULL,
  enroll_year SMALLINT NOT NULL,
  status      ENUM('在读','毕业','休学') NOT NULL DEFAULT '在读',
  CONSTRAINT fk_student_class FOREIGN KEY (class_id) REFERENCES class_info(class_id)
) ENGINE=InnoDB COMMENT='学生';

-- 6. 课程（含先修课自引用、容量、占用数、上课时段用于冲突检测）
CREATE TABLE course (
  course_id        INT AUTO_INCREMENT PRIMARY KEY,
  course_code      VARCHAR(32) NOT NULL UNIQUE,
  course_name      VARCHAR(64) NOT NULL,
  credit           DECIMAL(3,1) NOT NULL,
  class_hours      SMALLINT NOT NULL,
  semester         VARCHAR(16) NOT NULL COMMENT '如 2025-2026-1',
  capacity         INT NOT NULL DEFAULT 0,
  enrolled_count   INT NOT NULL DEFAULT 0,
  teacher_id       INT NOT NULL,
  prereq_course_id INT NULL,
  weekday          TINYINT NULL COMMENT '1-7',
  start_slot       TINYINT NULL COMMENT '开始节次',
  end_slot         TINYINT NULL COMMENT '结束节次',
  usual_weight     TINYINT NOT NULL DEFAULT 30 COMMENT '平时成绩权重%',
  final_weight     TINYINT NOT NULL DEFAULT 70 COMMENT '期末成绩权重%',
  status           ENUM('开课','停开') NOT NULL DEFAULT '开课',
  CONSTRAINT chk_credit   CHECK (credit > 0),
  CONSTRAINT chk_capacity CHECK (capacity > 0),
  CONSTRAINT chk_enrolled CHECK (enrolled_count >= 0 AND enrolled_count <= capacity),
  CONSTRAINT chk_weight   CHECK (usual_weight >= 0 AND final_weight >= 0 AND usual_weight + final_weight = 100),
  CONSTRAINT fk_course_teacher FOREIGN KEY (teacher_id) REFERENCES teacher(teacher_id),
  CONSTRAINT fk_course_prereq  FOREIGN KEY (prereq_course_id) REFERENCES course(course_id)
) ENGINE=InnoDB COMMENT='课程';

-- 7. 选课记录
CREATE TABLE enrollment (
  enrollment_id BIGINT AUTO_INCREMENT PRIMARY KEY,
  student_id    INT NOT NULL,
  course_id     INT NOT NULL,
  semester      VARCHAR(16) NOT NULL,
  status        ENUM('已选','已退') NOT NULL DEFAULT '已选',
  enroll_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  drop_time     DATETIME NULL,
  UNIQUE KEY uk_enroll (student_id, course_id, semester),
  CONSTRAINT fk_enroll_student FOREIGN KEY (student_id) REFERENCES student(student_id),
  CONSTRAINT fk_enroll_course  FOREIGN KEY (course_id)  REFERENCES course(course_id)
) ENGINE=InnoDB COMMENT='选课记录';

-- 8. 成绩（每门课一条最终成绩；补考/重修用 exam_type 区分并可覆盖）
CREATE TABLE grade (
  grade_id      BIGINT AUTO_INCREMENT PRIMARY KEY,
  enrollment_id BIGINT NOT NULL,
  usual_score   DECIMAL(5,2) NULL COMMENT '平时成绩',
  final_score   DECIMAL(5,2) NULL COMMENT '期末成绩',
  score         DECIMAL(5,2) NOT NULL COMMENT '最终成绩',
  exam_type     ENUM('平时','期末','总评','补考','重修') NOT NULL DEFAULT '期末',
  exam_time     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  teacher_id    INT NOT NULL,
  UNIQUE KEY uk_grade_enroll (enrollment_id),
  CONSTRAINT chk_score CHECK (score >= 0 AND score <= 100),
  CONSTRAINT chk_usual_score CHECK (usual_score IS NULL OR (usual_score >= 0 AND usual_score <= 100)),
  CONSTRAINT chk_final_score CHECK (final_score IS NULL OR (final_score >= 0 AND final_score <= 100)),
  CONSTRAINT fk_grade_enroll  FOREIGN KEY (enrollment_id) REFERENCES enrollment(enrollment_id),
  CONSTRAINT fk_grade_teacher FOREIGN KEY (teacher_id)    REFERENCES teacher(teacher_id)
) ENGINE=InnoDB COMMENT='成绩';

-- 9. 登录账号（密码 BCrypt 加密；ref_id 指向学生或教师，管理员可为 NULL）
CREATE TABLE user_account (
  user_id      INT AUTO_INCREMENT PRIMARY KEY,
  username     VARCHAR(64) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL COMMENT 'BCrypt 哈希，禁止明文',
  role         ENUM('STUDENT','TEACHER','ADMIN') NOT NULL,
  ref_id       INT NULL COMMENT '学生或教师主键；管理员可空',
  status       ENUM('启用','禁用') NOT NULL DEFAULT '启用',
  last_login   DATETIME NULL,
  CONSTRAINT chk_ref CHECK (ref_id IS NOT NULL OR role = 'ADMIN')
) ENGINE=InnoDB COMMENT='登录账号';

-- 10. 学业预警（按学期汇总不及格学分）
CREATE TABLE academic_warning (
  warning_id       BIGINT AUTO_INCREMENT PRIMARY KEY,
  student_id       INT NOT NULL,
  semester         VARCHAR(16) NOT NULL,
  failed_credits   DECIMAL(5,1) NOT NULL DEFAULT 0,
  threshold_credits DECIMAL(5,1) NOT NULL DEFAULT 10.0,
  warning_level    ENUM('黄色','红色') NOT NULL DEFAULT '黄色',
  create_time      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_warning (student_id, semester),
  CONSTRAINT fk_warning_student FOREIGN KEY (student_id) REFERENCES student(student_id)
) ENGINE=InnoDB COMMENT='学业预警';

-- 索引补充（高频查询字段；与 db/index.sql 保持一致，勿重复创建）
CREATE INDEX idx_enroll_student_sem ON enrollment(student_id, semester);
CREATE INDEX idx_enroll_course      ON enrollment(course_id);
CREATE INDEX idx_grade_enroll       ON grade(enrollment_id);
CREATE INDEX idx_course_semester    ON course(semester);
CREATE INDEX idx_course_teacher     ON course(teacher_id);
CREATE INDEX idx_student_class      ON student(class_id);
