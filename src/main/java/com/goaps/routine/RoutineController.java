package com.goaps.routine;

import jakarta.validation.Valid;

import com.goaps.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/Routine")
@RequiredArgsConstructor
public class RoutineController {

    private final RoutineService routineService;

    @PostMapping()
    public ResponseEntity<RoutineResponse> Create(
            @Valid @RequestBody RoutineRequest request
    ){
        return ResponseEntity.ok(routineService.create(request));
    }
    @GetMapping("/all")
    public List<RoutineResponse> listAllUserRoutines() {
        return routineService.listAllUserRoutines();
    }

    @PutMapping("/Update")
    public ResponseEntity<Void> updateRoutine(
            @Valid @RequestBody RoutineChangeRequest request
    ){
        routineService.update(request);
        return ResponseEntity.ok().build();
    }

    /** Speichert die manuelle Reihenfolge der Routinen des Benutzers. */
    @PutMapping("/Order")
    public ResponseEntity<Void> updateOrder(
            @Valid @RequestBody RoutineOrderRequest request
    ){
        routineService.updateOrder(request.getRoutineIds());
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/Delete")
    public ResponseEntity<Void> deleteRoutine(@RequestBody int id){
        routineService.delete(id);
        return ResponseEntity.ok().build();
    }
}
