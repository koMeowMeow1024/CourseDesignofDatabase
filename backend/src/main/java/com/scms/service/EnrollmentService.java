package com.scms.service;

import com.scms.common.BizException;
import com.scms.dto.EnrollRequest;
import com.scms.entity.Enrollment;
import com.scms.entity.Student;
import com.scms.mapper.EnrollmentMapper;
import com.scms.mapper.StudentMapper;
import com.scms.security.SecurityUtils;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class EnrollmentService {

    private final ProcedureService procedureService;
    private final EnrollmentMapper enrollmentMapper;
    private final StudentMapper studentMapper;
    private final JdbcTemplate jdbcTemplate;

    public EnrollmentService(ProcedureService procedureService, EnrollmentMapper enrollmentMapper,
                             StudentMapper studentMapper, JdbcTemplate jdbcTemplate) {
        this.procedureService = procedureService;
        this.enrollmentMapper = enrollmentMapper;
        this.studentMapper = studentMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    public void enroll(EnrollRequest req) {
        // 仅学生本人选课
        if (!SecurityUtils.isStudent()) {
            throw BizException.of(403, "无权限");
        }
        Integer studentId = SecurityUtils.getRefId();
        if (studentId == null) throw BizException.of(403, "无权限");
        Student student = studentMapper.selectById(studentId);
        if (student == null) throw BizException.of(404, "学生不存在");
        if (!"在读".equals(student.getStatus())) throw BizException.of(403, "当前学籍状态不可选课");

        ProcedureService.ProcResult r = procedureService.enrollCourse(studentId, req.getCourseId(), req.getSemester());
        procedureService.assertOk(r);
    }

    public void drop(Long enrollmentId) {
        if (!SecurityUtils.isStudent()) {
            throw BizException.of(403, "无权限");
        }
        Integer studentId = SecurityUtils.getRefId();
        Enrollment e = enrollmentMapper.selectById(enrollmentId);
        if (e == null) throw BizException.of(404, "选课记录不存在或已退");
        // 防越权：只能退自己的课
        if (!studentId.equals(e.getStudentId())) {
            throw BizException.of(403, "无权限");
        }
        ProcedureService.ProcResult r = procedureService.dropCourse(enrollmentId);
        procedureService.assertOk(r);
    }

    public List<Map<String, Object>> myCourses(String semester) {
        Integer studentId;
        if (SecurityUtils.isStudent()) {
            studentId = SecurityUtils.getRefId();
        } else if (SecurityUtils.isAdmin()) {
            // 管理员可通过 ?studentId= 查看（契约未强制，但方便调试）；无则拒绝模糊请求
            throw BizException.of(400, "studentId参数缺失（管理员请使用成绩/统计接口查询）");
        } else {
            throw BizException.of(403, "无权限");
        }
        if (studentId == null) throw BizException.of(403, "无权限");

        StringBuilder sql = new StringBuilder(
                "SELECT e.enrollment_id AS enrollmentId, c.course_name AS courseName, c.credit, e.status, g.score " +
                "FROM enrollment e " +
                "JOIN course c ON e.course_id = c.course_id " +
                "LEFT JOIN grade g ON g.enrollment_id = e.enrollment_id " +
                "WHERE e.student_id = ?");
        if (semester != null && !semester.isBlank()) {
            sql.append(" AND e.semester = ?");
            sql.append(" ORDER BY e.enroll_time DESC");
            return jdbcTemplate.queryForList(sql.toString(), studentId, semester.trim());
        }
        sql.append(" ORDER BY e.enroll_time DESC");
        return jdbcTemplate.queryForList(sql.toString(), studentId);
    }

    public List<Map<String, Object>> availableCourses(String semester) {
        if (!SecurityUtils.isStudent()) {
            throw BizException.of(403, "无权限");
        }
        Integer studentId = SecurityUtils.getRefId();
        if (studentId == null) throw BizException.of(403, "无权限");
        if (semester == null || semester.isBlank()) {
            throw BizException.of(400, "semester不能为空");
        }
        // 可选课程：本学期开课，未选（已选状态），容量未满，且先修课已通过（或无先修课）
        String sql = """
                SELECT c.course_id AS courseId,
                       c.course_code AS courseCode,
                       c.course_name AS courseName,
                       c.credit,
                       c.capacity,
                       c.enrolled_count AS enrolledCount,
                       t.name AS teacherName,
                       (c.capacity - c.enrolled_count) AS available,
                       c.weekday, c.start_slot AS startSlot, c.end_slot AS endSlot
                FROM course c
                JOIN teacher t ON c.teacher_id = t.teacher_id
                WHERE c.semester = ?
                  AND c.status = '开课'
                  AND c.enrolled_count < c.capacity
                  AND NOT EXISTS (
                      SELECT 1 FROM enrollment e
                      WHERE e.course_id = c.course_id AND e.student_id = ? AND e.semester = ? AND e.status = '已选'
                  )
                  AND (
                      c.prereq_course_id IS NULL
                      OR EXISTS (
                          SELECT 1 FROM enrollment e2
                          JOIN grade g2 ON g2.enrollment_id = e2.enrollment_id
                          WHERE e2.student_id = ? AND e2.course_id = c.prereq_course_id AND g2.score >= 60
                      )
                  )
                ORDER BY c.course_id
                """;
        return jdbcTemplate.queryForList(sql, semester.trim(), studentId, semester.trim(), studentId);
    }
}
