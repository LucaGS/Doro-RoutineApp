package com.goaps.push;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

import java.util.Map;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ExpoPushMessage {
    private String to;
    private String title;
    private String body;
    private Map<String, Object> data;
    private String sound;
    @JsonProperty("channelId")
    private String channelId;
}
