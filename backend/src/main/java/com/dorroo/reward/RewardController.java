package com.dorroo.reward;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/Reward")
public class RewardController {

    private final RewardService service;

    @GetMapping("/all")
    public List<RewardResponse> list() {
        return service.list();
    }

    @PostMapping
    public ResponseEntity<RewardResponse> create(@Valid @RequestBody RewardRequest request) {
        return ResponseEntity.ok(service.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RewardResponse> update(@PathVariable int id, @Valid @RequestBody RewardRequest request) {
        return ResponseEntity.ok(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable int id) {
        service.delete(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/redeem")
    public ResponseEntity<RewardSummaryResponse> redeem(@PathVariable int id) {
        return ResponseEntity.ok(service.redeem(id));
    }

    @GetMapping("/summary")
    public RewardSummaryResponse summary() {
        return service.summary();
    }
}
