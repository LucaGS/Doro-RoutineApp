package com.goaps.push;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class ExpoPushReceipt {
    private String status;
    private String message;
    @JsonProperty("details")
    private ExpoPushTicketDetails details;
}
