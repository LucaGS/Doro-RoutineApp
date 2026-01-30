package com.goaps.push;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class ExpoPushTicket {
    private String status;
    private String id;
    private String message;
    @JsonProperty("details")
    private ExpoPushTicketDetails details;
}
