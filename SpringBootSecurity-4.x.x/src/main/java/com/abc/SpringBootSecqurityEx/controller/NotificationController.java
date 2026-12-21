package com.abc.SpringBootSecqurityEx.controller;

import com.abc.SpringBootSecqurityEx.dtos.ApiResponse;
import com.abc.SpringBootSecqurityEx.dtos.NotificationDtos;
import com.abc.SpringBootSecqurityEx.service.NotificationService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notifications", description = "Per-user in-app notifications")
@PreAuthorize("isAuthenticated()")
public class NotificationController {
    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<NotificationDtos.NotificationResponse>>> list(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "false") boolean unreadOnly) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.findAll(authentication.getName(), page, size, unreadOnly),
                "Notifications retrieved"));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<ApiResponse<NotificationDtos.UnreadCountResponse>> unreadCount(
            Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.ok(
                new NotificationDtos.UnreadCountResponse(
                        service.unreadCount(authentication.getName())),
                "Unread notification count retrieved"));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<ApiResponse<NotificationDtos.NotificationResponse>> markRead(
            Authentication authentication, @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.markRead(id, authentication.getName()),
                "Notification marked as read"));
    }

    @PatchMapping("/read-all")
    public ResponseEntity<ApiResponse<Integer>> markAllRead(
            Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.markAllRead(authentication.getName()),
                "All notifications marked as read"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            Authentication authentication, @PathVariable Long id) {
        service.delete(id, authentication.getName());
        return ResponseEntity.ok(ApiResponse.ok(null, "Notification deleted"));
    }

    @GetMapping("/preferences")
    public ResponseEntity<ApiResponse<NotificationDtos.NotificationPreferenceResponse>> preferences(
            Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.getPreferences(authentication.getName()),
                "Notification preferences retrieved"));
    }

    @PutMapping("/preferences")
    public ResponseEntity<ApiResponse<NotificationDtos.NotificationPreferenceResponse>> updatePreferences(
            Authentication authentication,
            @Valid @RequestBody NotificationDtos.NotificationPreferenceRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(
                service.updatePreferences(authentication.getName(), request),
                "Notification preferences updated"));
    }
}
