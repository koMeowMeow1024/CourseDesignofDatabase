import request from './request'

// 认证接口
export const login = (data) => request.post('/auth/login', data)
export const logout = () => request.post('/auth/logout')
export const getMe = () => request.get('/auth/me')

// 基础数据（管理员维护；查询全角色可用）
export const listDepartments = () => request.get('/basic/departments')
export const listMajors = (params) => request.get('/basic/majors', { params })
export const listClasses = (params) => request.get('/basic/classes', { params })
export const listTeachers = (params) => request.get('/basic/teachers', { params })
export const listStudents = (params) => request.get('/basic/students', { params })
export const listCourses = (params) => request.get('/basic/courses', { params })

export const createMajor = (data) => request.post('/basic/majors', data)
export const updateMajor = (id, data) => request.put(`/basic/majors/${id}`, data)
export const deleteMajor = (id) => request.delete(`/basic/majors/${id}`)

export const createClass = (data) => request.post('/basic/classes', data)
export const updateClass = (id, data) => request.put(`/basic/classes/${id}`, data)
export const deleteClass = (id) => request.delete(`/basic/classes/${id}`)

export const createTeacher = (data) => request.post('/basic/teachers', data)
export const updateTeacher = (id, data) => request.put(`/basic/teachers/${id}`, data)
export const deleteTeacher = (id) => request.delete(`/basic/teachers/${id}`)

export const createStudent = (data) => request.post('/basic/students', data)
export const updateStudent = (id, data) => request.put(`/basic/students/${id}`, data)
export const deleteStudent = (id) => request.delete(`/basic/students/${id}`)

export const createCourse = (data) => request.post('/basic/courses', data)
export const updateCourse = (id, data) => request.put(`/basic/courses/${id}`, data)
export const deleteCourse = (id) => request.delete(`/basic/courses/${id}`)

// 选课（学生）
export const enrollCourse = (data) => request.post('/enrollment/enroll', data)
export const dropCourse = (data) => request.post('/enrollment/drop', data)
export const getMyEnrollments = (params) => request.get('/enrollment/my', { params })
export const getAvailableCourses = (params) => request.get('/enrollment/available', { params })

// 成绩
export const recordGrade = (data) => request.post('/grade/record', data)
export const getTranscript = (params) => request.get('/grade/transcript', { params })
export const getClassGrades = (params) => request.get('/grade/class', { params })
export const getRanking = (params) => request.get('/grade/ranking', { params })

// 统计与预警
export const getOverview = () => request.get('/stat/overview')
export const getEnrollStat = (params) => request.get('/stat/enroll', { params })
export const getWarnings = (params) => request.get('/stat/warnings', { params })
