package com.smartcity.urbanincident.controller;

import com.smartcity.urbanincident.service.PushService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Web Push subscription management. The browser asks permission, subscribes, and registers here. */
@RestController
@RequestMapping("/api/push")
@RequiredArgsConstructor
@Tag(name = "Push Notifications", description = "Web Push subscriptions (VAPID)")
public class PushController {

    private final PushService pushService;

    @GetMapping("/vapid-public-key")
    @Operation(summary = "VAPID public key used by the browser to subscribe")
    public ResponseEntity<Map<String, String>> vapidPublicKey() {
        return ResponseEntity.ok(Map.of("publicKey", pushService.getPublicKeyBase64Url()));
    }

    @PostMapping("/subscriptions")
    @Operation(summary = "Register this device/browser for push notifications of an actor")
    public ResponseEntity<Map<String, String>> subscribe(@RequestBody Map<String, String> body,
                                                         @RequestHeader(value = "User-Agent", required = false) String userAgent) {
        pushService.subscribe(
                body.get("endpoint"),
                body.get("p256dh"),
                body.get("auth"),
                body.getOrDefault("recipientType", "CITIZEN"),
                parseLong(body.get("recipientId")),
                userAgent);
        return ResponseEntity.ok(Map.of("status", "subscribed"));
    }

    @DeleteMapping("/subscriptions")
    @Operation(summary = "Unregister a device/browser endpoint")
    public ResponseEntity<Void> unsubscribe(@RequestParam String endpoint) {
        pushService.unsubscribe(endpoint);
        return ResponseEntity.noContent().build();
    }

    private Long parseLong(String v) {
        try {
            return v == null ? 0L : Long.parseLong(v);
        } catch (NumberFormatException ex) {
            return 0L;
        }
    }
}
