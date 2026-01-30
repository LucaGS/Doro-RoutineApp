package com.goaps.push;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.Map;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ExpoPushReceiptResponse {
    private Map<String, ExpoPushReceipt> data;
}
