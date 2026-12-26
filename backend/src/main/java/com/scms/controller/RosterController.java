package com.scms.controller;

import com.scms.common.Result;
import com.scms.service.PdfExportService;
import com.scms.service.RosterService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 教师端：所教班级花名册 */
@RestController
@RequestMapping("/api/teacher")
public class RosterController {

    private final RosterService rosterService;
    private final PdfExportService pdfExportService;

    public RosterController(RosterService rosterService, PdfExportService pdfExportService) {
        this.rosterService = rosterService;
        this.pdfExportService = pdfExportService;
    }

    @GetMapping("/roster")
    public Result<List<Map<String, Object>>> roster(
            @RequestParam(required = false) String semester) {
        return Result.ok(rosterService.myRoster(semester));
    }

    /** 单独导出某一门所教课程的花名册 PDF。 */
    @GetMapping("/roster/export/course")
    public ResponseEntity<byte[]> exportCourse(
            @RequestParam(required = false) String semester,
            @RequestParam Integer courseId) {
        return ScheduleController.pdf(pdfExportService.courseRosterPdf(semester, courseId));
    }

    /** 单独导出某一个所教班级的花名册 PDF。 */
    @GetMapping("/roster/export")
    public ResponseEntity<byte[]> export(
            @RequestParam(required = false) String semester,
            @RequestParam Integer classId) {
        return ScheduleController.pdf(pdfExportService.classRosterPdf(semester, classId));
    }
}
