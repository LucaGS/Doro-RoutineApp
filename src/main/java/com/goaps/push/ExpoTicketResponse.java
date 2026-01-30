package com.goaps.push;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ExpoTicketResponse {
    private List<ExpoPushTicket> data;
}
