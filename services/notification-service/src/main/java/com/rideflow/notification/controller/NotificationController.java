package com.rideflow.notification.controller;

import com.rideflow.notification.dto.NotificationResponse;
import com.rideflow.notification.service.NotificationService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/user/{userId}")
    public List<NotificationResponse> getByUserId(@PathVariable UUID userId) {
        return notificationService.getByUserId(userId);
    }
}
