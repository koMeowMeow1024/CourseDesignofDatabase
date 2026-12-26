package com.scms.controller;

import com.scms.common.Result;
import com.scms.dto.AiChatRequest;
import com.scms.service.AiAssistantService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiAssistantService aiAssistantService;

    public AiController(AiAssistantService aiAssistantService) {
        this.aiAssistantService = aiAssistantService;
    }

    /** 当前已配置密钥的模型，供右上角助手切换 */
    @GetMapping("/models")
    public Result<java.util.List<Map<String, String>>> models() {
        return Result.ok(aiAssistantService.models());
    }

    @PostMapping("/chat")
    public Result<Map<String, String>> chat(@RequestBody AiChatRequest request) {
        String reply = aiAssistantService.chat(request);
        return Result.ok(Map.of("reply", reply));
    }
}
