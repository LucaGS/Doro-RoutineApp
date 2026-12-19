package com.dorroo.history;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/RoutineRun")
public class RoutineRunController {

    private final RoutineRunService service;

    @PostMapping
    public ResponseEntity<RoutineRunResponse> record(@Valid @RequestBody RoutineRunRequest request) {
        return ResponseEntity.ok(service.record(request));
    }

    @GetMapping("/all")
    public List<RoutineRunResponse> list(@RequestParam(defaultValue = "90") int days) {
        return service.list(days);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable int id) {
        service.delete(id);
        return ResponseEntity.ok().build();
    }
}
