package com.scms.service;

import com.scms.common.BizException;
import com.scms.security.SecurityUtils;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 我的课表：学生按“已选且开课”的课程，教师按“本人所授且开课”的课程。
 * 时间字段来自 course 表的 weekday/start_slot/end_slot。
 */
@Service
public class ScheduleService {

    private final JdbcTemplate jdbcTemplate;

    public ScheduleService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT_FIELDS =
            "SELECT c.course_id AS courseId, c.course_code AS courseCode, c.course_name AS courseName, " +
            "c.credit, c.semester, c.weekday, c.start_slot AS startSlot, c.end_slot AS endSlot, " +
            "t.name AS teacherName, c.status AS status ";

    public List<Map<String, Object>> mySchedule(String semester) {
        String sem = (semester == null || semester.isBlank()) ? null : semester.trim();

        if (SecurityUtils.isStudent()) {
            Integer studentId = SecurityUtils.getRefId();
            if (studentId == null) throw BizException.of(403, "无权限");
            String sql = SELECT_FIELDS +
                    "FROM enrollment e " +
                    "JOIN course c ON e.course_id = c.course_id " +
                    "JOIN teacher t ON c.teacher_id = t.teacher_id " +
                    "WHERE e.student_id = ? AND e.status = '已选' AND c.status = '开课' ";
            if (sem != null) sql += "AND e.semester = ? ";
            sql += "ORDER BY c.weekday, c.start_slot, c.course_id";
            return sem == null
                    ? jdbcTemplate.queryForList(sql, studentId)
                    : jdbcTemplate.queryForList(sql, studentId, sem);
        }

        if (SecurityUtils.isTeacher()) {
            Integer teacherId = SecurityUtils.getRefId();
            if (teacherId == null) throw BizException.of(403, "无权限");
            String sql = SELECT_FIELDS +
                    "FROM course c " +
                    "JOIN teacher t ON c.teacher_id = t.teacher_id " +
                    "WHERE c.teacher_id = ? AND c.status = '开课' ";
            if (sem != null) sql += "AND c.semester = ? ";
            sql += "ORDER BY c.weekday, c.start_slot, c.course_id";
            return sem == null
                    ? jdbcTemplate.queryForList(sql, teacherId)
                    : jdbcTemplate.queryForList(sql, teacherId, sem);
        }

        throw BizException.of(403, "无权限：课表仅学生与教师可查看");
    }
}
