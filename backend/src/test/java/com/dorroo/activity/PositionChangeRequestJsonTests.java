package com.dorroo.activity;

import org.junit.jupiter.api.Test;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PositionChangeRequestJsonTests {

    @Test
    void readsReorderBodyFromJson() {
        String body = "[{\"activityId\":5,\"position\":0},{\"activityId\":7,\"position\":1}]";

        List<PositionChangeRequest> requests = JsonMapper.builder().build()
                .readValue(body, new TypeReference<List<PositionChangeRequest>>() {});

        assertEquals(2, requests.size());
        assertEquals(5, requests.get(0).getActivityId());
        assertEquals(0, requests.get(0).getPosition());
        assertEquals(7, requests.get(1).getActivityId());
        assertEquals(1, requests.get(1).getPosition());
    }
}
