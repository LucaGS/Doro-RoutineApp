package com.goaps.push;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class ExpoPushTicketDetails {
    @JsonProperty("error")
    private String error;
}
