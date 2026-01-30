package com.goaps.push;

import com.goaps.device.DeviceTokenService;
import com.goaps.user.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/push")
@RequiredArgsConstructor
public class PushController {

    private final ExpoPushService expoPushService;
    private final DeviceTokenService deviceTokenService;
    private final UserRepository userRepository;

    @PostMapping("/test")
    public ResponseEntity<Void> sendTest(@RequestBody PushTestRequest request) {
        var user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new EntityNotFoundException("User not found"));
        var tokens = deviceTokenService.getEnabledTokenStringsForUser(user.getId());
        expoPushService.sendPushToTokens(tokens, request.getTitle(), request.getBody(), request.getData());
        return ResponseEntity.accepted().build();
    }
}
