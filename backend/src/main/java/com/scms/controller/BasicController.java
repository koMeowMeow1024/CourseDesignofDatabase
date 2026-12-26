package com.scms.controller;

import com.scms.common.BizException;
import com.scms.common.PageResult;
import com.scms.common.Result;
import com.scms.entity.*;
import com.scms.security.SecurityUtils;
import com.scms.service.BasicService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/basic")
public class BasicController {

    private final BasicService basicService;

    public BasicController(BasicService basicService) {
        this.basicService = basicService;
    }

    // ---------- 部门 ----------
    @GetMapping("/departments")
    public Result<PageResult<Department>> listDepartments(@RequestParam(defaultValue = "1") int page,
                                                          @RequestParam(defaultValue = "10") int size,
                                                          @RequestParam(required = false) String keyword) {
        return Result.ok(basicService.listDepartments(page, size, keyword));
    }

    // ---------- 专业 ----------
    @GetMapping("/majors")
    public Result<PageResult<Major>> listMajors(@RequestParam(defaultValue = "1") int page,
                                                @RequestParam(defaultValue = "10") int size,
                                                @RequestParam(required = false) String keyword) {
        return Result.ok(basicService.listMajors(page, size, keyword));
    }

    @PostMapping("/majors")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Major> createMajor(@RequestBody Major body) {
        body.setMajorId(null);
        return Result.ok(basicService.saveMajor(body));
    }

    @PutMapping({"/majors", "/majors/{id}"})
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Major> updateMajor(@PathVariable(required = false) Integer id, @RequestBody Major body) {
        if (id != null) body.setMajorId(id);
        if (body.getMajorId() == null) throw BizException.of(400, "majorId不能为空");
        return Result.ok(basicService.saveMajor(body));
    }

    @DeleteMapping({"/majors/{id}", "/majors"})
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> deleteMajor(@PathVariable(required = false) Integer id, @RequestParam(required = false) Integer majorId) {
        Integer target = id != null ? id : majorId;
        if (target == null) throw BizException.of(400, "majorId不能为空");
        basicService.deleteMajor(target);
        return Result.ok();
    }

    // ---------- 班级 ----------
    @GetMapping("/classes")
    public Result<PageResult<ClassInfo>> listClasses(@RequestParam(defaultValue = "1") int page,
                                                     @RequestParam(defaultValue = "10") int size,
                                                     @RequestParam(required = false) String keyword) {
        return Result.ok(basicService.listClasses(page, size, keyword));
    }

    @PostMapping("/classes")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<ClassInfo> createClass(@RequestBody ClassInfo body) {
        body.setClassId(null);
        return Result.ok(basicService.saveClass(body));
    }

    @PutMapping({"/classes", "/classes/{id}"})
    @PreAuthorize("hasRole('ADMIN')")
    public Result<ClassInfo> updateClass(@PathVariable(required = false) Integer id, @RequestBody ClassInfo body) {
        if (id != null) body.setClassId(id);
        if (body.getClassId() == null) throw BizException.of(400, "classId不能为空");
        return Result.ok(basicService.saveClass(body));
    }

    @DeleteMapping({"/classes/{id}", "/classes"})
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> deleteClass(@PathVariable(required = false) Integer id, @RequestParam(required = false) Integer classId) {
        Integer target = id != null ? id : classId;
        if (target == null) throw BizException.of(400, "classId不能为空");
        basicService.deleteClass(target);
        return Result.ok();
    }

    // ---------- 教师 ----------
    @GetMapping("/teachers")
    public Result<PageResult<Teacher>> listTeachers(@RequestParam(defaultValue = "1") int page,
                                                    @RequestParam(defaultValue = "10") int size,
                                                    @RequestParam(required = false) String keyword) {
        return Result.ok(basicService.listTeachers(page, size, keyword));
    }

    @PostMapping("/teachers")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Teacher> createTeacher(@RequestBody Teacher body) {
        body.setTeacherId(null);
        return Result.ok(basicService.saveTeacher(body));
    }

    @PutMapping({"/teachers", "/teachers/{id}"})
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Teacher> updateTeacher(@PathVariable(required = false) Integer id, @RequestBody Teacher body) {
        if (id != null) body.setTeacherId(id);
        if (body.getTeacherId() == null) throw BizException.of(400, "teacherId不能为空");
        return Result.ok(basicService.saveTeacher(body));
    }

    @DeleteMapping({"/teachers/{id}", "/teachers"})
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> deleteTeacher(@PathVariable(required = false) Integer id, @RequestParam(required = false) Integer teacherId) {
        Integer target = id != null ? id : teacherId;
        if (target == null) throw BizException.of(400, "teacherId不能为空");
        basicService.deleteTeacher(target);
        return Result.ok();
    }

    // ---------- 学生 ----------
    @GetMapping("/students")
    public Result<PageResult<Student>> listStudents(@RequestParam(defaultValue = "1") int page,
                                                    @RequestParam(defaultValue = "10") int size,
                                                    @RequestParam(required = false) String keyword) {
        return Result.ok(basicService.listStudents(page, size, keyword));
    }

    @PostMapping("/students")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Student> createStudent(@RequestBody Student body) {
        body.setStudentId(null);
        return Result.ok(basicService.saveStudent(body));
    }

    @PutMapping({"/students", "/students/{id}"})
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Student> updateStudent(@PathVariable(required = false) Integer id, @RequestBody Student body) {
        if (id != null) body.setStudentId(id);
        if (body.getStudentId() == null) throw BizException.of(400, "studentId不能为空");
        return Result.ok(basicService.saveStudent(body));
    }

    @DeleteMapping({"/students/{id}", "/students"})
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> deleteStudent(@PathVariable(required = false) Integer id, @RequestParam(required = false) Integer studentId) {
        Integer target = id != null ? id : studentId;
        if (target == null) throw BizException.of(400, "studentId不能为空");
        basicService.deleteStudent(target);
        return Result.ok();
    }

    // ---------- 课程 ----------
    @GetMapping("/courses")
    public Result<PageResult<Course>> listCourses(@RequestParam(defaultValue = "1") int page,
                                                  @RequestParam(defaultValue = "10") int size,
                                                  @RequestParam(required = false) String keyword,
                                                  @RequestParam(required = false) String semester) {
        // 教师端“我的课程”用本接口展示：教师只看自己所教课程；管理员/学生看全量
        Integer teacherId = null;
        if (SecurityUtils.isTeacher()) {
            teacherId = SecurityUtils.getRefId();
        }
        return Result.ok(basicService.listCourses(page, size, keyword, semester, teacherId));
    }

    @PostMapping("/courses")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Course> createCourse(@RequestBody Course body) {
        body.setCourseId(null);
        return Result.ok(basicService.saveCourse(body));
    }

    @PutMapping({"/courses", "/courses/{id}"})
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Course> updateCourse(@PathVariable(required = false) Integer id, @RequestBody Course body) {
        if (id != null) body.setCourseId(id);
        if (body.getCourseId() == null) throw BizException.of(400, "courseId不能为空");
        return Result.ok(basicService.saveCourse(body));
    }

    @DeleteMapping({"/courses/{id}", "/courses"})
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> deleteCourse(@PathVariable(required = false) Integer id, @RequestParam(required = false) Integer courseId) {
        Integer target = id != null ? id : courseId;
        if (target == null) throw BizException.of(400, "courseId不能为空");
        basicService.deleteCourse(target);
        return Result.ok();
    }

    @PutMapping({"/courses/{id}/weights", "/courses/weights"})
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public Result<Course> updateCourseWeights(@PathVariable(required = false) Integer id, @RequestBody java.util.Map<String, Object> body) {
        Integer courseId = id != null ? id : (body.get("courseId") == null ? null : Integer.valueOf(String.valueOf(body.get("courseId"))));
        Integer usualWeight = body.get("usualWeight") == null ? null : Integer.valueOf(String.valueOf(body.get("usualWeight")));
        Integer finalWeight = body.get("finalWeight") == null ? null : Integer.valueOf(String.valueOf(body.get("finalWeight")));
        return Result.ok(basicService.updateCourseWeights(courseId, usualWeight, finalWeight));
    }
}
