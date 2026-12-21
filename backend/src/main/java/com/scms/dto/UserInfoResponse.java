package com.scms.dto;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserInfoResponse {
    private Integer userId;
    private String username;
    private String role;
    private String name;
    /** 业务主键：学生为 student_id，教师为 teacher_id，管理员为空 */
    private Integer refId;
    /** 业务编号：学生为学号 student_no，教师为工号 teacher_no，管理员为空 */
    private String bizNo;
    /** 所属院系名称（学生按班级->专业->院系，教师按 teacher.dept_id） */
    private String deptName;
    /** 所属专业名称（仅学生） */
    private String majorName;
    /** 所属班级名称（仅学生） */
    private String className;
}
