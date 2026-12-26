package com.scms.service;

import com.scms.common.BizException;
import com.scms.security.SecurityUtils;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 教师端“所教课程花名册”：当前教师所授课程下已选课的学生，
 * 关联班级/专业/院系，按课程分组展示。
 */
@Service
public class RosterService {

    private final JdbcTemplate jdbcTemplate;

    public RosterService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Map<String, Object>> myRoster(String semester) {
        if (!SecurityUtils.isTeacher()) {
            throw BizException.of(403, "无权限：花名册仅教师可查看");
        }
        Integer teacherId = SecurityUtils.getRefId();
        if (teacherId == null) throw BizException.of(403, "无权限");

        return query(teacherId, semester, null, null);
    }

    /** 某一门所教课程：本学期修读该课程的学生。 */
    public List<Map<String, Object>> courseRoster(String semester, Integer courseId) {
        if (!SecurityUtils.isTeacher()) {
            throw BizException.of(403, "无权限：花名册仅教师可查看");
        }
        Integer teacherId = SecurityUtils.getRefId();
        if (teacherId == null) throw BizException.of(403, "无权限");
        if (courseId == null) throw BizException.of(400, "请选择要导出的课程");

        List<Map<String, Object>> rows = query(teacherId, semester, null, courseId);
        if (rows.isEmpty()) {
            throw BizException.of(404, "这门课本学期没有学生");
        }
        return rows;
    }

    /** 某一个所教班级：本学期修读该教师课程的学生。班级必须出现在该教师的授课名单里。 */
    public List<Map<String, Object>> classRoster(String semester, Integer classId) {
        if (!SecurityUtils.isTeacher()) {
            throw BizException.of(403, "无权限：花名册仅教师可查看");
        }
        Integer teacherId = SecurityUtils.getRefId();
        if (teacherId == null) throw BizException.of(403, "无权限");
        if (classId == null) throw BizException.of(400, "请选择要导出的班级");

        List<Map<String, Object>> rows = query(teacherId, semester, classId, null);
        if (rows.isEmpty()) {
            throw BizException.of(404, "这个班本学期没有修读你课程的学生");
        }
        return rows;
    }

    private List<Map<String, Object>> query(Integer teacherId, String semester, Integer classId, Integer courseId) {
        StringBuilder sql = new StringBuilder(
                "SELECT DISTINCT s.student_id AS studentId, s.student_no AS studentNo, s.name AS name, " +
                "c.class_id AS classId, c.class_name AS className, m.major_name AS majorName, d.dept_name AS deptName, " +
                "cc.course_id AS courseId, cc.course_code AS courseCode, cc.course_name AS courseName " +
                "FROM course cc " +
                "JOIN enrollment e ON e.course_id = cc.course_id AND e.status = '已选' " +
                "JOIN student s ON s.student_id = e.student_id " +
                "LEFT JOIN class_info c ON c.class_id = s.class_id " +
                "LEFT JOIN major m ON m.major_id = c.major_id " +
                "LEFT JOIN department d ON d.dept_id = m.dept_id " +
                "WHERE cc.teacher_id = ? AND cc.status = '开课' ");
        List<Object> args = new java.util.ArrayList<>();
        args.add(teacherId);
        if (semester != null && !semester.isBlank()) {
            sql.append("AND cc.semester = ? ");
            args.add(semester.trim());
        }
        if (classId != null) {
            sql.append("AND c.class_id = ? ");
            args.add(classId);
        }
        if (courseId != null) {
            sql.append("AND cc.course_id = ? ");
            args.add(courseId);
        }
        sql.append("ORDER BY s.student_no, cc.course_code");
        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }
}
