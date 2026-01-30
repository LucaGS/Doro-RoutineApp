package com.goaps.push;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/push")
@RequiredArgsConstructor
public class PushController {

    private final PushService pushService;

    @PostMapping("/test")
    public ResponseEntity<Void> sendTest(@RequestBody PushTestRequest request) {
        pushService.sendToUser(request.getUserId(), request.getTitle(), request.getBody(), request.getData());
        return ResponseEntity.accepted().build();
    }
}
