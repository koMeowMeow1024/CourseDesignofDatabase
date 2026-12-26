package com.scms.controller;

import com.scms.common.Result;
import com.scms.service.PdfExportService;
import com.scms.service.ScheduleService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/schedule")
public class ScheduleController {

    private final ScheduleService scheduleService;
    private final PdfExportService pdfExportService;

    public ScheduleController(ScheduleService scheduleService, PdfExportService pdfExportService) {
        this.scheduleService = scheduleService;
        this.pdfExportService = pdfExportService;
    }

    /** 我的课表：按当前登录人返回本周课程节次（学生=已选课程，教师=所授课程） */
    @GetMapping("/my")
    public Result<List<Map<String, Object>>> my(@RequestParam(required = false) String semester) {
        return Result.ok(scheduleService.mySchedule(semester));
    }

    /** 导出我的课表 PDF。学生、教师可用，管理员不可用。 */
    @GetMapping("/my/export")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) String semester) {
        return pdf(pdfExportService.schedulePdf(semester));
    }

    static ResponseEntity<byte[]> pdf(PdfExportService.ExportFile file) {
        String encoded = URLEncoder.encode(file.filename(), StandardCharsets.UTF_8).replace("+", "%20");
        String fallback = file.filename().contains("花名册") ? "roster.pdf" : "schedule.pdf";
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + fallback + "\"; filename*=UTF-8''" + encoded)
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(file.bytes());
    }
}
