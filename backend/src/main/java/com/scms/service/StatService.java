package com.scms.service;

import com.scms.common.BizException;
import com.scms.security.SecurityUtils;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class StatService {

    private final JdbcTemplate jdbcTemplate;

    public StatService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Map<String, Object> overview() {
        if (!SecurityUtils.isAdmin()) {
            throw BizException.of(403, "无权限");
        }
        Map<String, Object> data = new HashMap<>();
        Long studentCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM student", Long.class);
        Long courseCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM course", Long.class);
        Long enrollmentCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM enrollment WHERE status='已选'", Long.class);
        Long teacherCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM teacher", Long.class);
        Long warningCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM academic_warning WHERE failed_credits >= threshold_credits", Long.class);
        data.put("studentCount", studentCount == null ? 0 : studentCount);
        data.put("courseCount", courseCount == null ? 0 : courseCount);
        data.put("enrollmentCount", enrollmentCount == null ? 0 : enrollmentCount);
        data.put("teacherCount", teacherCount == null ? 0 : teacherCount);
        data.put("warningCount", warningCount == null ? 0 : warningCount);
        return data;
    }

    public List<Map<String, Object>> enrollStat(String semester) {
        if (!SecurityUtils.isAdmin() && !SecurityUtils.isTeacher()) {
            throw BizException.of(403, "无权限");
        }
        StringBuilder sql = new StringBuilder("""
                SELECT c.course_id AS courseId,
                       c.course_code AS courseCode,
                       c.course_name AS courseName,
                       c.semester,
                       c.capacity,
                       c.enrolled_count AS enrolledCount,
                       (c.capacity - c.enrolled_count) AS remainCount,
                       t.name AS teacherName
                FROM course c
                JOIN teacher t ON c.teacher_id = t.teacher_id
                WHERE 1=1
                """);
        if (SecurityUtils.isTeacher()) {
            Integer teacherId = SecurityUtils.getRefId();
            if (teacherId == null) throw BizException.of(403, "无权限");
            if (semester != null && !semester.isBlank()) {
                sql.append(" AND c.teacher_id = ? AND c.semester = ?");
                sql.append(" ORDER BY c.semester DESC, c.course_code");
                return jdbcTemplate.queryForList(sql.toString(), teacherId, semester.trim());
            }
            sql.append(" AND c.teacher_id = ?");
            sql.append(" ORDER BY c.semester DESC, c.course_code");
            return jdbcTemplate.queryForList(sql.toString(), teacherId);
        } else {
            if (semester != null && !semester.isBlank()) {
                sql.append(" AND c.semester = ?");
                sql.append(" ORDER BY c.semester DESC, c.course_code");
                return jdbcTemplate.queryForList(sql.toString(), semester.trim());
            }
            sql.append(" ORDER BY c.semester DESC, c.course_code");
            return jdbcTemplate.queryForList(sql.toString());
        }
    }

    public List<Map<String, Object>> warnings(String semester) {
        if (SecurityUtils.isStudent()) {
            // 学生只看自己的预警（按 token 中的 ref_id，忽略任何外部传入的 studentId）
            Integer studentId = SecurityUtils.getRefId();
            if (studentId == null) throw BizException.of(403, "无权限");
            StringBuilder sql = new StringBuilder("""
                    SELECT w.warning_id AS warningId,
                           s.student_id AS studentId,
                           s.student_no AS studentNo,
                           s.name AS studentName,
                           ci.class_name AS className,
                           w.semester,
                           w.failed_credits AS failedCredits,
                           w.threshold_credits AS thresholdCredits,
                           w.warning_level AS warningLevel,
                           w.warning_level AS level,
                           '学业预警' AS warningType,
                           NULL AS gpa,
                           w.update_time AS updateTime,
                           w.create_time AS createTime
                    FROM academic_warning w
                    JOIN student s ON w.student_id = s.student_id
                    JOIN class_info ci ON s.class_id = ci.class_id
                    WHERE w.student_id = ? AND w.failed_credits >= w.threshold_credits
                    """);
            if (semester != null && !semester.isBlank()) {
                sql.append(" AND w.semester = ?");
                sql.append(" ORDER BY w.semester DESC, w.failed_credits DESC");
                return jdbcTemplate.queryForList(sql.toString(), studentId, semester.trim());
            }
            sql.append(" ORDER BY w.semester DESC, w.failed_credits DESC");
            return jdbcTemplate.queryForList(sql.toString(), studentId);
        }
        if (!SecurityUtils.isAdmin() && !SecurityUtils.isTeacher()) {
            throw BizException.of(403, "无权限");
        }
        StringBuilder sql = new StringBuilder("""
                SELECT DISTINCT w.warning_id AS warningId,
                       s.student_id AS studentId,
                       s.student_no AS studentNo,
                       s.name AS studentName,
                       ci.class_name AS className,
                       w.semester,
                       w.failed_credits AS failedCredits,
                       w.threshold_credits AS thresholdCredits,
                       w.warning_level AS warningLevel,
                       w.warning_level AS level,
                       w.update_time AS updateTime,
                       w.create_time AS createTime
                FROM academic_warning w
                JOIN student s ON w.student_id = s.student_id
                JOIN class_info ci ON s.class_id = ci.class_id
                """);
        if (SecurityUtils.isTeacher()) {
            // 仅所教课学生
            Integer teacherId = SecurityUtils.getRefId();
            if (teacherId == null) throw BizException.of(403, "无权限");
            sql.append("""
                    JOIN enrollment e ON e.student_id = s.student_id AND e.semester = w.semester AND e.status = '已选'
                    JOIN course c ON c.course_id = e.course_id AND c.teacher_id = ?
                    WHERE w.failed_credits >= w.threshold_credits
                    """);
            if (semester != null && !semester.isBlank()) {
                sql.append(" AND w.semester = ?");
                sql.append(" ORDER BY w.semester DESC, w.failed_credits DESC");
                return jdbcTemplate.queryForList(sql.toString(), teacherId, semester.trim());
            }
            sql.append(" ORDER BY w.semester DESC, w.failed_credits DESC");
            return jdbcTemplate.queryForList(sql.toString(), teacherId);
        }
        sql.append(" WHERE w.failed_credits >= w.threshold_credits");
        if (semester != null && !semester.isBlank()) {
            sql.append(" AND w.semester = ?");
            sql.append(" ORDER BY w.semester DESC, w.failed_credits DESC");
            return jdbcTemplate.queryForList(sql.toString(), semester.trim());
        }
        sql.append(" ORDER BY w.semester DESC, w.failed_credits DESC");
        return jdbcTemplate.queryForList(sql.toString());
    }
}
