package com.inventory.security.config;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/actuator/health")
public class ActuatorControllerTest {

    @GetMapping
    public ResponseEntity<String> actuatorPathTest() {
        return ResponseEntity.ok("Success");
    }
}