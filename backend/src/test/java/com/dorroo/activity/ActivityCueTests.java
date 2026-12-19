package com.dorroo.activity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class ActivityCueTests {

    private ActivityChangeRequest change() {
        ActivityChangeRequest request = new ActivityChangeRequest();
        request.setName("Zähne");
        request.setDuration(5);
        request.setPosition(0);
        return request;
    }

    @Test
    void updateFrom_SetsCueAndSounds() {
        Activity activity = Activity.builder().name("Zähne").build();
        ActivityChangeRequest request = change();
        request.setCuePercent(60);
        request.setCueSound(" pling ");
        request.setEndSound("gong");

        activity.updateFrom(request);

        assertEquals(60, activity.getCuePercent());
        assertEquals("pling", activity.getCueSound());
        assertEquals("gong", activity.getEndSound());
    }

    @Test
    void updateFrom_MissingFieldsKeepValues_BlankResetsSound() {
        Activity activity = Activity.builder().cuePercent(40).cueSound("pling").endSound("gong").build();
        ActivityChangeRequest request = change();
        request.setEndSound("");

        activity.updateFrom(request);

        assertEquals(40, activity.getCuePercent());
        assertEquals("pling", activity.getCueSound());
        assertNull(activity.getEndSound());
    }
}
