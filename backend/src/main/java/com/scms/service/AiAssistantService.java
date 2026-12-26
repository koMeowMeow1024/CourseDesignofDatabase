package com.scms.service;

import com.scms.common.BizException;
import com.scms.config.AiProperties;
import com.scms.dto.AiChatRequest;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 用 LangChain4j 按所选模型调用对应厂商。密钥为空的厂商不会出现在列表里。
 */
@Service
public class AiAssistantService {

    private static final String SYSTEM_PROMPT = """
            你是“学业与选课管理系统”里的助手，用简体中文，语气像一位耐心的同学。
            左侧菜单只有这些，不要编造别的名字：
            学生：个人中心、我的课程、我的课表、我的成绩单、我的预警。选课和退课都在“我的课程”。
            教师：个人中心、我的课程、我的课表、成绩录入、课程排名、所教课程花名册。
            管理员：个人中心、学生管理、课程管理、统计与预警。
            右上角姓名悬停可以进账号管理或退出。不要索要或重复密码、密钥。回答尽量短，先给结论。
            """;

    private static final int MAX_TURNS = 8;
    private static final int MAX_CHARS = 2000;

    private final AiProperties properties;

    public AiAssistantService(AiProperties properties) {
        this.properties = properties;
    }

    public List<Map<String, String>> models() {
        List<Map<String, String>> list = new ArrayList<>();
        if (present(properties.getDeepseekKey())) {
            list.add(model("deepseek-chat", "DeepSeek", "DeepSeek"));
            list.add(model("deepseek-reasoner", "DeepSeek 思考", "DeepSeek"));
        }
        if (present(properties.getDashscopeKey())) {
            list.add(model("qwen-plus", "通义千问 Plus", "通义千问"));
            list.add(model("qwen-flash", "通义千问 Flash", "通义千问"));
        }
        return list;
    }

    public String chat(AiChatRequest request) {
        if (request == null || request.getModelId() == null || request.getModelId().isBlank()) {
            throw BizException.of(400, "请先选择一个模型");
        }
        String modelId = request.getModelId().trim();
        boolean known = models().stream().anyMatch(m -> modelId.equals(m.get("id")));
        if (!known) {
            throw BizException.of(400, "这个模型现在不可用");
        }
        List<AiChatRequest.Message> incoming = request.getMessages() == null ? List.of() : request.getMessages();
        if (incoming.isEmpty()) {
            throw BizException.of(400, "请输入要问的内容");
        }
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(SystemMessage.from(SYSTEM_PROMPT));
        int start = Math.max(0, incoming.size() - MAX_TURNS);
        for (int i = start; i < incoming.size(); i++) {
            AiChatRequest.Message turn = incoming.get(i);
            String content = turn.getContent() == null ? "" : turn.getContent().trim();
            if (content.isEmpty()) {
                continue;
            }
            if (content.length() > MAX_CHARS) {
                content = content.substring(0, MAX_CHARS);
            }
            if ("assistant".equalsIgnoreCase(turn.getRole())) {
                messages.add(AiMessage.from(content));
            } else {
                messages.add(UserMessage.from(content));
            }
        }
        if (messages.size() < 2) {
            throw BizException.of(400, "请输入要问的内容");
        }
        try {
            ChatModel model = build(modelId);
            ChatResponse response = model.chat(ChatRequest.builder().messages(messages).build());
            String text = response.aiMessage() == null ? null : response.aiMessage().text();
            if (text == null || text.isBlank()) {
                throw BizException.of(502, "模型没有返回文字，换一个模型再试");
            }
            return text.trim();
        } catch (BizException e) {
            throw e;
        } catch (RuntimeException e) {
            throw BizException.of(502, "模型暂时没有回应：" + safe(e));
        }
    }

    private ChatModel build(String modelId) {
        Duration timeout = Duration.ofSeconds(90);
        if (modelId.startsWith("gemini")) {
            return GoogleAiGeminiChatModel.builder()
                    .apiKey(properties.getGeminiKey().trim())
                    .modelName(modelId)
                    .temperature(0.4)
                    .timeout(timeout)
                    .build();
        }
        OpenAiChatModel.OpenAiChatModelBuilder builder = OpenAiChatModel.builder()
                .modelName(modelId)
                .temperature(0.4)
                .timeout(timeout)
                .logRequests(false)
                .logResponses(false);
        if (modelId.startsWith("deepseek")) {
            builder.baseUrl("https://api.deepseek.com/v1").apiKey(properties.getDeepseekKey().trim());
        } else if (modelId.startsWith("qwen")) {
            builder.baseUrl("https://dashscope.aliyuncs.com/compatible-mode/v1")
                    .apiKey(properties.getDashscopeKey().trim());
        } else {
            builder.apiKey(properties.getOpenaiKey().trim());
        }
        return builder.build();
    }

    private static Map<String, String> model(String id, String label, String provider) {
        Map<String, String> row = new LinkedHashMap<>();
        row.put("id", id);
        row.put("label", label);
        row.put("provider", provider);
        return row;
    }

    private static boolean present(String key) {
        return key != null && !key.isBlank();
    }

    private static String safe(Throwable e) {
        String message = e.getMessage() == null ? "调用失败" : e.getMessage();
        message = message.replaceAll("(?i)sk-[A-Za-z0-9._\\-]+", "sk-***");
        message = message.replaceAll("AQ\\.[A-Za-z0-9_\\-]+", "AQ.***");
        message = message.replaceAll("(?i)(api[_-]?key\\s*[=:]\\s*)\\S+", "$1***");
        if (message.length() > 160) {
            message = message.substring(0, 160);
        }
        return message;
    }
}
