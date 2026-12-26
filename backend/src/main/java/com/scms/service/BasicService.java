package com.scms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.scms.common.BizException;
import com.scms.common.PageResult;
import com.scms.entity.*;
import com.scms.mapper.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class BasicService {

    private final DepartmentMapper departmentMapper;
    private final MajorMapper majorMapper;
    private final ClassInfoMapper classInfoMapper;
    private final TeacherMapper teacherMapper;
    private final StudentMapper studentMapper;
    private final CourseMapper courseMapper;
    private final UserAccountMapper userAccountMapper;
    private final EnrollmentMapper enrollmentMapper;

    public BasicService(DepartmentMapper departmentMapper, MajorMapper majorMapper,
                        ClassInfoMapper classInfoMapper, TeacherMapper teacherMapper,
                        StudentMapper studentMapper, CourseMapper courseMapper,
                        UserAccountMapper userAccountMapper, EnrollmentMapper enrollmentMapper) {
        this.departmentMapper = departmentMapper;
        this.majorMapper = majorMapper;
        this.classInfoMapper = classInfoMapper;
        this.teacherMapper = teacherMapper;
        this.studentMapper = studentMapper;
        this.courseMapper = courseMapper;
        this.userAccountMapper = userAccountMapper;
        this.enrollmentMapper = enrollmentMapper;
    }

    // ---------- 部门 ----------
    public PageResult<Department> listDepartments(int page, int size, String keyword) {
        Page<Department> p = new Page<>(page, size);
        LambdaQueryWrapper<Department> qw = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            qw.like(Department::getDeptName, keyword.trim());
        }
        qw.orderByAsc(Department::getDeptId);
        departmentMapper.selectPage(p, qw);
        return PageResult.of(p.getRecords(), p.getTotal(), page, size);
    }

    // ---------- 专业 ----------
    public PageResult<Major> listMajors(int page, int size, String keyword) {
        Page<Major> p = new Page<>(page, size);
        LambdaQueryWrapper<Major> qw = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) qw.like(Major::getMajorName, keyword.trim());
        qw.orderByAsc(Major::getMajorId);
        majorMapper.selectPage(p, qw);
        return PageResult.of(p.getRecords(), p.getTotal(), page, size);
    }

    public Major saveMajor(Major m) {
        if (!StringUtils.hasText(m.getMajorName()) || m.getDeptId() == null) {
            throw BizException.of(400, "参数错误");
        }
        requireDept(m.getDeptId());
        if (m.getMajorId() == null) {
            majorMapper.insert(m);
        } else {
            requireMajor(m.getMajorId());
            majorMapper.updateById(m);
        }
        return majorMapper.selectById(m.getMajorId());
    }

    public void deleteMajor(Integer id) {
        requireMajor(id);
        // 检查是否被班级引用
        Long cnt = classInfoMapper.selectCount(new LambdaQueryWrapper<ClassInfo>().eq(ClassInfo::getMajorId, id));
        if (cnt != null && cnt > 0) throw BizException.of(400, "该专业下存在班级，无法删除");
        majorMapper.deleteById(id);
    }

    // ---------- 班级 ----------
    public PageResult<ClassInfo> listClasses(int page, int size, String keyword) {
        Page<ClassInfo> p = new Page<>(page, size);
        LambdaQueryWrapper<ClassInfo> qw = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) qw.like(ClassInfo::getClassName, keyword.trim());
        qw.orderByAsc(ClassInfo::getClassId);
        classInfoMapper.selectPage(p, qw);
        return PageResult.of(p.getRecords(), p.getTotal(), page, size);
    }

    public ClassInfo saveClass(ClassInfo c) {
        if (!StringUtils.hasText(c.getClassName()) || c.getMajorId() == null || c.getGradeYear() == null) {
            throw BizException.of(400, "参数错误");
        }
        requireMajor(c.getMajorId());
        if (c.getHeadTeacherId() != null) requireTeacher(c.getHeadTeacherId());
        if (c.getClassId() == null) {
            classInfoMapper.insert(c);
        } else {
            requireClass(c.getClassId());
            classInfoMapper.updateById(c);
        }
        return classInfoMapper.selectById(c.getClassId());
    }

    public void deleteClass(Integer id) {
        requireClass(id);
        Long cnt = studentMapper.selectCount(new LambdaQueryWrapper<Student>().eq(Student::getClassId, id));
        if (cnt != null && cnt > 0) throw BizException.of(400, "该班级下存在学生，无法删除");
        classInfoMapper.deleteById(id);
    }

    // ---------- 教师 ----------
    public PageResult<Teacher> listTeachers(int page, int size, String keyword) {
        Page<Teacher> p = new Page<>(page, size);
        LambdaQueryWrapper<Teacher> qw = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            qw.and(w -> w.like(Teacher::getName, kw).or().like(Teacher::getTeacherNo, kw));
        }
        qw.orderByAsc(Teacher::getTeacherId);
        teacherMapper.selectPage(p, qw);
        return PageResult.of(p.getRecords(), p.getTotal(), page, size);
    }

    public Teacher saveTeacher(Teacher t) {
        if (!StringUtils.hasText(t.getTeacherNo()) || !StringUtils.hasText(t.getName()) || t.getDeptId() == null) {
            throw BizException.of(400, "参数错误");
        }
        requireDept(t.getDeptId());
        if (t.getTeacherId() == null) {
            teacherMapper.insert(t);
        } else {
            requireTeacher(t.getTeacherId());
            teacherMapper.updateById(t);
        }
        return teacherMapper.selectById(t.getTeacherId());
    }

    public void deleteTeacher(Integer id) {
        requireTeacher(id);
        Long c1 = courseMapper.selectCount(new LambdaQueryWrapper<Course>().eq(Course::getTeacherId, id));
        if (c1 != null && c1 > 0) throw BizException.of(400, "该教师存在授课安排，无法删除");
        Long c2 = classInfoMapper.selectCount(new LambdaQueryWrapper<ClassInfo>().eq(ClassInfo::getHeadTeacherId, id));
        if (c2 != null && c2 > 0) throw BizException.of(400, "该教师为班主任，无法删除");
        teacherMapper.deleteById(id);
    }

    // ---------- 学生 ----------
    public PageResult<Student> listStudents(int page, int size, String keyword) {
        Page<Student> p = new Page<>(page, size);
        LambdaQueryWrapper<Student> qw = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            qw.and(w -> w.like(Student::getName, kw).or().like(Student::getStudentNo, kw));
        }
        qw.orderByAsc(Student::getStudentId);
        studentMapper.selectPage(p, qw);
        return PageResult.of(p.getRecords(), p.getTotal(), page, size);
    }

    public Student saveStudent(Student s) {
        if (!StringUtils.hasText(s.getStudentNo()) || !StringUtils.hasText(s.getName())
                || s.getClassId() == null || s.getEnrollYear() == null) {
            throw BizException.of(400, "参数错误");
        }
        requireClass(s.getClassId());
        s.setGender(normalizeGender(s.getGender()));
        s.setStatus(normalizeStudentStatus(s.getStatus()));
        if (s.getStudentId() == null) {
            studentMapper.insert(s);
        } else {
            requireStudent(s.getStudentId());
            studentMapper.updateById(s);
        }
        return studentMapper.selectById(s.getStudentId());
    }

    public void deleteStudent(Integer id) {
        // 有选课记录则不允许物理删除，避免破坏选课/成绩历史（外键也会拦截，提前给出友好提示）
        requireStudent(id);
        // 有选课记录则不允许物理删除，避免破坏选课/成绩历史（外键也会拦截，提前给出友好提示）
        Long cnt = enrollmentMapper.selectCount(new LambdaQueryWrapper<Enrollment>().eq(Enrollment::getStudentId, id));
        if (cnt != null && cnt > 0) throw BizException.of(400, "该学生已有选课记录，无法删除");
        Long acc = userAccountMapper.selectCount(new LambdaQueryWrapper<UserAccount>()
                .eq(UserAccount::getRole, "STUDENT").eq(UserAccount::getRefId, id));
        if (acc != null && acc > 0) throw BizException.of(400, "该学生存在登录账号，无法删除");
        studentMapper.deleteById(id);
    }

    // ---------- 课程 ----------
    /**
     * 课程列表。teacherId 不为空时只返回该教师所授课程（教师端“我的课程”）；
     * semester 不为空时按学期筛选。
     */
    public PageResult<Course> listCourses(int page, int size, String keyword, String semester, Integer teacherId) {
        Page<Course> p = new Page<>(page, size);
        LambdaQueryWrapper<Course> qw = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            qw.and(w -> w.like(Course::getCourseName, kw).or().like(Course::getCourseCode, kw));
        }
        if (StringUtils.hasText(semester)) {
            qw.eq(Course::getSemester, semester.trim());
        }
        if (teacherId != null) {
            qw.eq(Course::getTeacherId, teacherId);
        }
        qw.orderByDesc(Course::getCourseId);
        courseMapper.selectPage(p, qw);
        return PageResult.of(p.getRecords(), p.getTotal(), page, size);
    }

    public PageResult<Course> listCourses(int page, int size, String keyword) {
        return listCourses(page, size, keyword, null, null);
    }

    public Course saveCourse(Course c) {
        if (!StringUtils.hasText(c.getCourseCode()) || !StringUtils.hasText(c.getCourseName())
                || c.getCredit() == null || c.getClassHours() == null || !StringUtils.hasText(c.getSemester())
                || c.getCapacity() == null || c.getTeacherId() == null) {
            throw BizException.of(400, "参数错误");
        }
        if (c.getCredit().signum() <= 0) throw BizException.of(400, "学分必须大于0");
        if (c.getCapacity() <= 0) throw BizException.of(400, "容量必须大于0");
        // 成绩结算规则：默认平时30% + 期末70%
        if (c.getUsualWeight() == null && c.getFinalWeight() == null) {
            c.setUsualWeight(30);
            c.setFinalWeight(70);
        } else if (c.getUsualWeight() == null || c.getFinalWeight() == null) {
            throw BizException.of(400, "平时权重和期末权重需同时填写");
        }
        if (c.getUsualWeight() < 0 || c.getFinalWeight() < 0 || c.getUsualWeight() + c.getFinalWeight() != 100) {
            throw BizException.of(400, "平时权重与期末权重之和必须为100");
        }
        // 前后端值域统一：数据库 ENUM 为 开课/停开、男/女、在读/毕业/休学；
        // 前端若传了英文枚举（OPEN/CLOSED/M/F/ACTIVE）在这里归一化，避免落库报错
        c.setStatus(normalizeCourseStatus(c.getStatus()));
        requireTeacher(c.getTeacherId());
        if (c.getPrereqCourseId() != null) {
            requireCourse(c.getPrereqCourseId());
            if (c.getCourseId() != null && c.getPrereqCourseId().equals(c.getCourseId())) {
                throw BizException.of(400, "先修课不能是自己");
            }
        }
        if (!StringUtils.hasText(c.getStatus())) c.setStatus("开课");
        if (c.getCourseId() == null) {
            c.setEnrolledCount(0);
            courseMapper.insert(c);
        } else {
            Course existing = requireCourse(c.getCourseId());
            // 不允许通过 CRUD 直接篡改已选人数
            c.setEnrolledCount(existing.getEnrolledCount());
            // 容量不得小于已选人数
            if (c.getCapacity() < existing.getEnrolledCount()) {
                throw BizException.of(400, "容量不能小于已选人数");
            }
            courseMapper.updateById(c);
        }
        return courseMapper.selectById(c.getCourseId());
    }

    private String normalizeCourseStatus(String status) {
        if (!StringUtils.hasText(status)) return "开课";
        String s = status.trim();
        if ("OPEN".equalsIgnoreCase(s) || "1".equals(s)) return "开课";
        if ("CLOSED".equalsIgnoreCase(s) || "0".equals(s)) return "停开";
        if ("开课".equals(s) || "停开".equals(s)) return s;
        return s;
    }

    private String normalizeGender(String gender) {
        if (!StringUtils.hasText(gender)) return "男";
        String g = gender.trim();
        if ("M".equalsIgnoreCase(g) || "男".equals(g) || "1".equals(g)) return "男";
        if ("F".equalsIgnoreCase(g) || "女".equals(g) || "0".equals(g)) return "女";
        return g;
    }

    private String normalizeStudentStatus(String status) {
        if (!StringUtils.hasText(status)) return "在读";
        String s = status.trim();
        if ("ACTIVE".equalsIgnoreCase(s) || "1".equals(s)) return "在读";
        if ("INACTIVE".equalsIgnoreCase(s) || "0".equals(s)) return "休学";
        return s;
    }

        public void deleteCourse(Integer id) {
        requireCourse(id);
        // 有选课记录则拒绝
        try {
            courseMapper.deleteById(id);
        } catch (Exception e) {
            throw BizException.of(400, "该课程已有选课记录，无法删除");
        }
    }

    public Course updateCourseWeights(Integer courseId, Integer usualWeight, Integer finalWeight) {
        if (courseId == null) throw BizException.of(400, "courseId不能为空");
        if (usualWeight == null || finalWeight == null) throw BizException.of(400, "请填写平时和期末权重");
        if (usualWeight < 0 || finalWeight < 0 || usualWeight + finalWeight != 100) {
            throw BizException.of(400, "平时权重与期末权重之和必须为100");
        }
        Course existing = requireCourse(courseId);
        // 教师只能改自己课程
        if (com.scms.security.SecurityUtils.isTeacher()) {
            Integer refId = com.scms.security.SecurityUtils.getRefId();
            if (refId == null || !refId.equals(existing.getTeacherId())) {
                throw BizException.of(403, "无权限");
            }
        } else if (!com.scms.security.SecurityUtils.isAdmin()) {
            throw BizException.of(403, "无权限");
        }
        existing.setUsualWeight(usualWeight);
        existing.setFinalWeight(finalWeight);
        courseMapper.updateById(existing);
        return courseMapper.selectById(courseId);
    }

    // ---------- 存在性校验 ----------
    private void requireDept(Integer id) {
        if (id == null || departmentMapper.selectById(id) == null) throw BizException.of(404, "院系不存在");
    }
    private Major requireMajor(Integer id) {
        Major m = majorMapper.selectById(id);
        if (m == null) throw BizException.of(404, "专业不存在");
        return m;
    }
    private ClassInfo requireClass(Integer id) {
        ClassInfo c = classInfoMapper.selectById(id);
        if (c == null) throw BizException.of(404, "班级不存在");
        return c;
    }
    public Teacher requireTeacher(Integer id) {
        Teacher t = teacherMapper.selectById(id);
        if (t == null) throw BizException.of(404, "教师不存在");
        return t;
    }
    public Student requireStudent(Integer id) {
        Student s = studentMapper.selectById(id);
        if (s == null) throw BizException.of(404, "学生不存在");
        return s;
    }
    public Course requireCourse(Integer id) {
        Course c = courseMapper.selectById(id);
        if (c == null) throw BizException.of(404, "课程不存在");
        return c;
    }
}
