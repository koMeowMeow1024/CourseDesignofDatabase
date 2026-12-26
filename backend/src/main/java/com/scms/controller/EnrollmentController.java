package com.scms.controller;

import com.scms.common.Result;
import com.scms.dto.DropRequest;
import com.scms.dto.EnrollRequest;
import com.scms.service.EnrollmentService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/enrollment")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @PostMapping("/enroll")
    public Result<Void> enroll(@Valid @RequestBody EnrollRequest req) {
        enrollmentService.enroll(req);
        return Result.ok();
    }

    @PostMapping("/drop")
    public Result<Void> drop(@Valid @RequestBody DropRequest req) {
        enrollmentService.drop(req.getEnrollmentId());
        return Result.ok();
    }

    @GetMapping("/my")
    public Result<List<Map<String, Object>>> my(@RequestParam(required = false) String semester) {
        return Result.ok(enrollmentService.myCourses(semester));
    }

    @GetMapping("/available")
    public Result<List<Map<String, Object>>> available(@RequestParam String semester) {
        return Result.ok(enrollmentService.availableCourses(semester));
    }

    @GetMapping("/semesters")
    public Result<List<String>> semesters() {
        return Result.ok(enrollmentService.listSemesters());
    }

    @GetMapping("/credit-stats")
    public Result<Map<String, Object>> creditStats(@RequestParam(required = false) String semester) {
        return Result.ok(enrollmentService.creditStats(semester));
    }
}
