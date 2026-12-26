package com.scms.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class AiChatRequest {
    private String modelId;
    private List<Message> messages = new ArrayList<>();

    @Data
    public static class Message {
        private String role;
        private String content;
    }
}
