package com.scms.service;

import com.scms.common.BizException;
import lombok.AllArgsConstructor;
import lombok.Data;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.Types;

/**
 * 调用数据库存储过程，统一映射 OUT code/msg 到业务异常。
 */
@Service
public class ProcedureService {

    private final JdbcTemplate jdbcTemplate;

    public ProcedureService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Data
    @AllArgsConstructor
    public static class ProcResult {
        private int code;
        private String msg;
    }

    public ProcResult enrollCourse(int studentId, int courseId, String semester) {
        return jdbcTemplate.execute((Connection con) -> {
            try (CallableStatement cs = con.prepareCall("{call sp_enroll_course(?,?,?,?,?)}")) {
                cs.setInt(1, studentId);
                cs.setInt(2, courseId);
                cs.setString(3, semester);
                cs.registerOutParameter(4, Types.INTEGER);
                cs.registerOutParameter(5, Types.VARCHAR);
                cs.execute();
                return new ProcResult(cs.getInt(4), cs.getString(5));
            }
        });
    }

    public ProcResult dropCourse(long enrollmentId) {
        return jdbcTemplate.execute((Connection con) -> {
            try (CallableStatement cs = con.prepareCall("{call sp_drop_course(?,?,?)}")) {
                cs.setLong(1, enrollmentId);
                cs.registerOutParameter(2, Types.INTEGER);
                cs.registerOutParameter(3, Types.VARCHAR);
                cs.execute();
                return new ProcResult(cs.getInt(2), cs.getString(3));
            }
        });
    }

    public ProcResult recordGrade(long enrollmentId, BigDecimal usualScore, BigDecimal finalScore, String examType, int teacherId) {
        return jdbcTemplate.execute((Connection con) -> {
            try (CallableStatement cs = con.prepareCall("{call sp_record_grade(?,?,?,?,?,?,?)}")) {
                cs.setLong(1, enrollmentId);
                if (usualScore == null) cs.setNull(2, Types.DECIMAL); else cs.setBigDecimal(2, usualScore);
                if (finalScore == null) cs.setNull(3, Types.DECIMAL); else cs.setBigDecimal(3, finalScore);
                cs.setString(4, examType);
                cs.setInt(5, teacherId);
                cs.registerOutParameter(6, Types.INTEGER);
                cs.registerOutParameter(7, Types.VARCHAR);
                cs.execute();
                return new ProcResult(cs.getInt(6), cs.getString(7));
            }
        });
    }

    /**
     * 将存储过程结果转换为异常/正常返回。
     */
    public void assertOk(ProcResult r) {
        if (r == null) {
            throw BizException.of(500, "系统错误");
        }
        if (r.getCode() != 0) {
            throw BizException.of(r.getCode(), r.getMsg() == null ? "操作失败" : r.getMsg());
        }
    }
}
