package com.scms.controller;

import com.scms.common.Result;
import com.scms.service.StatService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stat")
public class StatController {

    private final StatService statService;

    public StatController(StatService statService) {
        this.statService = statService;
    }

    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        return Result.ok(statService.overview());
    }

    @GetMapping("/enroll")
    public Result<List<Map<String, Object>>> enroll(@RequestParam(required = false) String semester) {
        return Result.ok(statService.enrollStat(semester));
    }

    @GetMapping("/warnings")
    public Result<List<Map<String, Object>>> warnings(@RequestParam(required = false) String semester) {
        return Result.ok(statService.warnings(semester));
    }
}
