package com.ZzicGo.monitoring;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.actuate.health.HealthEndpoint;
import org.springframework.boot.actuate.health.Status;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Keeps the existing deploy/Synthetic health URL on the application port. */
@RestController
@Profile("metrics")
@RequiredArgsConstructor
public class PublicHealthController {
    private final HealthEndpoint healthEndpoint;

    @GetMapping("/actuator/health")
    public ResponseEntity<Map<String, String>> health() {
        Status status = healthEndpoint.health().getStatus();
        int code = Status.DOWN.equals(status) || Status.OUT_OF_SERVICE.equals(status) ? 503 : 200;
        return ResponseEntity.status(code).body(Map.of("status", status.getCode()));
    }
}
