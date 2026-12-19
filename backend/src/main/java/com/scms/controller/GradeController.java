package com.scms.controller;

import com.scms.common.Result;
import com.scms.dto.GradeRecordRequest;
import com.scms.service.GradeService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/grade")
public class GradeController {

    private final GradeService gradeService;

    public GradeController(GradeService gradeService) {
        this.gradeService = gradeService;
    }

    @PostMapping("/record")
    public Result<Void> record(@Valid @RequestBody GradeRecordRequest req) {
        gradeService.record(req);
        return Result.ok();
    }

    @GetMapping("/transcript")
    public Result<List<Map<String, Object>>> transcript(@RequestParam(required = false) Integer studentId,
                                                        @RequestParam(required = false) String semester) {
        return Result.ok(gradeService.transcript(studentId, semester));
    }

    @GetMapping("/class")
    public Result<List<Map<String, Object>>> classGrades(@RequestParam Integer classId,
                                                         @RequestParam(required = false) String semester) {
        return Result.ok(gradeService.classGrades(classId, semester));
    }

    @GetMapping("/ranking")
    public Result<List<Map<String, Object>>> ranking(@RequestParam Integer courseId,
                                                     @RequestParam(required = false) String semester,
                                                     @RequestParam(defaultValue = "false") boolean includeUngraded) {
        return Result.ok(gradeService.ranking(courseId, semester, includeUngraded));
    }
}
