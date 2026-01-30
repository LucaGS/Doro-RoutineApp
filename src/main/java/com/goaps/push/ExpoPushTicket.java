package com.goaps.push;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.Map;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ExpoPushTicket {
    private String status;
    private String id;
    private String message;
    private Map<String, String> details;
}
