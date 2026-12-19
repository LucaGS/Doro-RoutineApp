package com.dorroo.push;

import com.dorroo.user.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class PushController {
    private final PushService pushService;

    /** Schickt eine Test-Benachrichtigung an alle Geräte des angemeldeten Benutzers. */
    @PostMapping("/api/v1/push/test")
    public PushService.Result test() {
        return pushService.sendToUser(CurrentUser.get(),
                "Dorroo", "Test: Push-Benachrichtigungen funktionieren 🎉", Map.of("kind", "test"));
    }
}
