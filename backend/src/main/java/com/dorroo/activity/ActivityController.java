package com.dorroo.activity;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequiredArgsConstructor
@Validated
@RestController
@RequestMapping("api/v1/Activity")
public class ActivityController {

    private final ActivityService activityService;

    @PostMapping()
    public ResponseEntity<ActivityResponse> Create(
            @Valid @RequestBody ActivityRequest request
    ){
        return ResponseEntity.ok(activityService.create(request));
    }

    @GetMapping("/routine/{routineId}")
    public List<ActivityResponse> listAllUserRoutines(@PathVariable int routineId) {
        return activityService.getAllForRoutine(routineId);
    }

    @PostMapping("/UpdateActivityOrder")
    public ResponseEntity<Void> updateActivityPositions(
            @RequestBody @Size(max = 500) List<@Valid PositionChangeRequest> requests
    ){
        activityService.updatePositions(requests);
        return ResponseEntity.ok().build();
    }
    @PutMapping("/Update")
    public ResponseEntity<Void>update(
            @Valid @RequestBody ActivityChangeRequest request
    ){
        activityService.update(request);
        return ResponseEntity.ok().build();
    }
    @DeleteMapping("/Delete")
    public ResponseEntity<Void>delete(@RequestBody int id){
        activityService.delete(id);
        return ResponseEntity.ok().build();
    }

}
