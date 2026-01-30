package com.goaps.push;

import lombok.Data;

import java.util.Map;

@Data
public class PushTestRequest {
    private Integer userId;
    private String title;
    private String body;
    private Map<String, Object> data;
}
