package com.scms.service;

import com.scms.common.BizException;
import com.scms.dto.GradeRecordRequest;
import com.scms.entity.Course;
import com.scms.entity.Enrollment;
import com.scms.entity.Student;
import com.scms.mapper.CourseMapper;
import com.scms.mapper.EnrollmentMapper;
import com.scms.mapper.StudentMapper;
import com.scms.security.SecurityUtils;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class GradeService {

    private final ProcedureService procedureService;
    private final EnrollmentMapper enrollmentMapper;
    private final CourseMapper courseMapper;
    private final StudentMapper studentMapper;
    private final JdbcTemplate jdbcTemplate;

    private static final Set<String> EXAM_TYPES = Set.of("平时", "期末", "补考", "重修", "总评");

    public GradeService(ProcedureService procedureService, EnrollmentMapper enrollmentMapper,
                        CourseMapper courseMapper, StudentMapper studentMapper, JdbcTemplate jdbcTemplate) {
        this.procedureService = procedureService;
        this.enrollmentMapper = enrollmentMapper;
        this.courseMapper = courseMapper;
        this.studentMapper = studentMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    public void record(GradeRecordRequest req) {
        if (!SecurityUtils.isTeacher() && !SecurityUtils.isAdmin()) {
            throw BizException.of(403, "无权限");
        }
        if (!EXAM_TYPES.contains(req.getExamType())) {
            throw BizException.of(400, "examType不合法");
        }
        if ("总评".equals(req.getExamType())) {
            if (req.getUsualScore() == null || req.getFinalScore() == null) {
                throw BizException.of(400, "总评需同时填写平时成绩和期末成绩");
            }
        } else if ("平时".equals(req.getExamType())) {
            if (req.getUsualScore() == null) throw BizException.of(400, "请填写平时成绩");
        } else if ("期末".equals(req.getExamType())) {
            if (req.getFinalScore() == null) throw BizException.of(400, "请填写期末成绩");
        } else {
            if (req.getUsualScore() == null && req.getFinalScore() == null) {
                throw BizException.of(400, "请填写成绩");
            }
        }
        Enrollment e = enrollmentMapper.selectById(req.getEnrollmentId());
        if (e == null || !"已选".equals(e.getStatus())) {
            throw BizException.of(404, "选课记录无效");
        }
        Course course = courseMapper.selectById(e.getCourseId());
        if (course == null) {
            throw BizException.of(404, "课程不存在");
        }
        int teacherId;
        if (SecurityUtils.isTeacher()) {
            Integer refId = SecurityUtils.getRefId();
            if (refId == null || !refId.equals(course.getTeacherId())) {
                throw BizException.of(403, "无权限");
            }
            teacherId = refId;
        } else {
            teacherId = course.getTeacherId();
        }
        ProcedureService.ProcResult r = procedureService.recordGrade(
                req.getEnrollmentId(), req.getUsualScore(), req.getFinalScore(), req.getExamType(), teacherId);
        procedureService.assertOk(r);
    }

    public List<Map<String, Object>> transcript(Integer studentId, String semester) {
        Integer targetStudentId;
        if (SecurityUtils.isStudent()) {
            targetStudentId = SecurityUtils.getRefId();
            if (targetStudentId == null) throw BizException.of(403, "无权限");
            // 学生只能查自己；若传了别人的 id 直接拒绝
            if (studentId != null && !studentId.equals(targetStudentId)) {
                throw BizException.of(403, "无权限");
            }
        } else if (SecurityUtils.isAdmin()) {
            if (studentId == null) throw BizException.of(400, "studentId不能为空");
            targetStudentId = studentId;
        } else {
            // 教师不在契约允许范围
            throw BizException.of(403, "无权限");
        }

        Student student = studentMapper.selectById(targetStudentId);
        if (student == null) throw BizException.of(404, "学生不存在");

        StringBuilder sql = new StringBuilder("""
                SELECT s.student_no AS studentNo,
                       s.name AS studentName,
                       c.course_code AS courseCode,
                       c.course_name AS courseName,
                       c.credit,
                       e.semester,
                       g.usual_score AS usualScore,
                       g.final_score AS finalScore,
                       g.score,
                       g.exam_type AS examType,
                       c.usual_weight AS usualWeight,
                       c.final_weight AS finalWeight,
                       CASE WHEN g.score IS NULL THEN '未录入'
                            WHEN g.score >= 60 THEN '通过' ELSE '不及格' END AS result
                FROM enrollment e
                JOIN student s ON e.student_id = s.student_id
                JOIN course c ON e.course_id = c.course_id
                LEFT JOIN grade g ON g.enrollment_id = e.enrollment_id
                WHERE e.student_id = ? AND e.status = '已选'
                """);
        if (semester != null && !semester.isBlank()) {
            sql.append(" AND e.semester = ?");
            sql.append(" ORDER BY e.semester DESC, c.course_code");
            return jdbcTemplate.queryForList(sql.toString(), targetStudentId, semester.trim());
        }
        sql.append(" ORDER BY e.semester DESC, c.course_code");
        return jdbcTemplate.queryForList(sql.toString(), targetStudentId);
    }

    public List<Map<String, Object>> classGrades(Integer classId, String semester) {
        if (!SecurityUtils.isTeacher() && !SecurityUtils.isAdmin()) {
            throw BizException.of(403, "无权限");
        }
        if (classId == null) throw BizException.of(400, "classId不能为空");

        StringBuilder sql = new StringBuilder("""
                SELECT s.student_no AS studentNo,
                       s.name AS studentName,
                       c.course_name AS courseName,
                       c.course_code AS courseCode,
                       e.semester,
                       g.score,
                       g.exam_type AS examType
                FROM enrollment e
                JOIN student s ON e.student_id = s.student_id
                JOIN course c ON e.course_id = c.course_id
                LEFT JOIN grade g ON g.enrollment_id = e.enrollment_id
                WHERE s.class_id = ? AND e.status = '已选'
                """);
        // 教师只能看自己所教课程的成绩
        if (SecurityUtils.isTeacher()) {
            Integer teacherId = SecurityUtils.getRefId();
            if (teacherId == null) throw BizException.of(403, "无权限");
            if (semester != null && !semester.isBlank()) {
                sql.append(" AND c.teacher_id = ? AND e.semester = ?");
                sql.append(" ORDER BY s.student_no, c.course_code");
                return jdbcTemplate.queryForList(sql.toString(), classId, teacherId, semester.trim());
            } else {
                sql.append(" AND c.teacher_id = ?");
                sql.append(" ORDER BY e.semester DESC, s.student_no, c.course_code");
                return jdbcTemplate.queryForList(sql.toString(), classId, teacherId);
            }
        } else {
            if (semester != null && !semester.isBlank()) {
                sql.append(" AND e.semester = ?");
                sql.append(" ORDER BY s.student_no, c.course_code");
                return jdbcTemplate.queryForList(sql.toString(), classId, semester.trim());
            }
            sql.append(" ORDER BY e.semester DESC, s.student_no, c.course_code");
            return jdbcTemplate.queryForList(sql.toString(), classId);
        }
    }

    /**
     * 课程排名。includeUngraded=true 时（教师成绩录入页使用）也返回该课程尚未出成绩的已选学生，
     * 此时未出成绩的行 score 为 NULL、ranking 为 NULL。
     */
    public List<Map<String, Object>> ranking(Integer courseId, String semester, boolean includeUngraded) {
        if (!SecurityUtils.isTeacher() && !SecurityUtils.isAdmin()) {
            throw BizException.of(403, "无权限");
        }
        if (courseId == null) throw BizException.of(400, "courseId不能为空");
        Course course = courseMapper.selectById(courseId);
        if (course == null) throw BizException.of(404, "课程不存在");

        if (SecurityUtils.isTeacher()) {
            Integer teacherId = SecurityUtils.getRefId();
            if (teacherId == null || !teacherId.equals(course.getTeacherId())) {
                throw BizException.of(403, "无权限");
            }
        }

        String gradeJoin = includeUngraded
                ? "LEFT JOIN grade g ON g.enrollment_id = e.enrollment_id"
                : "JOIN grade g ON g.enrollment_id = e.enrollment_id";
        StringBuilder sql = new StringBuilder("SELECT e.enrollment_id AS enrollmentId, "
                + "s.student_no AS studentNo, s.name AS studentName, ci.class_name AS className, "
                + "c.course_name AS courseName, e.semester, g.usual_score AS usualScore, g.final_score AS finalScore, "
                + "g.score, g.exam_type AS examType, c.usual_weight AS usualWeight, c.final_weight AS finalWeight, "
                + "RANK() OVER (ORDER BY g.score DESC) AS ranking "
                + "FROM enrollment e "
                + "JOIN student s ON e.student_id = s.student_id "
                + "JOIN class_info ci ON ci.class_id = s.class_id "
                + "JOIN course c ON e.course_id = c.course_id "
                + gradeJoin + " "
                + "WHERE e.course_id = ? AND e.status = '已选' ");
        if (semester != null && !semester.isBlank()) {
            sql.append(" AND e.semester = ?");
            sql.append(" ORDER BY (g.score IS NULL), g.score DESC, s.student_no");
            return jdbcTemplate.queryForList(sql.toString(), courseId, semester.trim());
        }
        sql.append(" ORDER BY e.semester DESC, (g.score IS NULL), g.score DESC, s.student_no");
        return jdbcTemplate.queryForList(sql.toString(), courseId);
    }

    public List<Map<String, Object>> ranking(Integer courseId, String semester) {
        return ranking(courseId, semester, false);
    }
}
