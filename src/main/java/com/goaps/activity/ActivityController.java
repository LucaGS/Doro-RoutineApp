package com.goaps.activity;

import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@AllArgsConstructor
@RestController
@RequestMapping("api/v1/Activity")
public class ActivityController {

    private final ActivityService activityService;
    //
    @PostMapping()
    public ResponseEntity<ActivityResponse> Create(
            @RequestBody ActivityRequest request
    ){
        return ResponseEntity.ok(activityService.create(request));
    }

    @GetMapping("/routine/{routineId}")
    public List<ActivityResponse> listAllUserRoutines(@PathVariable int routineId) {
        return activityService.getAllForRoutine(routineId);
    }

<<<<<<< HEAD
    @PostMapping("/Update")
=======
    @PostMapping("/UpdateActivityOrder")
>>>>>>> e35c2799ced6eef2caeb9052e52586427d82ca2b
    public ResponseEntity<Void> updateActivityPositions(
            @RequestBody List<PositionChangeRequest> requests
    ){
        activityService.updatePositions(requests);
        return ResponseEntity.ok().build();
    }

}
