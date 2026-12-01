package com.logistics.routeiq.operations.controller;

import com.logistics.routeiq.operations.dto.Member4Dtos.NotificationDto;
import com.logistics.routeiq.operations.service.NotificationService;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

	private final NotificationService notificationService;

	public NotificationController(NotificationService notificationService) {
		this.notificationService = notificationService;
	}

	@GetMapping
	public List<NotificationDto> myNotifications(Authentication authentication) {
		return notificationService.getNotificationsForUser(authentication.getName());
	}

	@GetMapping("/unread-count")
	public Map<String, Long> unreadCount(Authentication authentication) {
		return Map.of("unreadCount", notificationService.getUnreadCount(authentication.getName()));
	}

	@PatchMapping("/{id}/read")
	public NotificationDto markRead(@PathVariable Long id, Authentication authentication) {
		return notificationService.markAsRead(id, authentication.getName());
	}

	@PatchMapping("/read-all")
	public Map<String, String> markAllRead(Authentication authentication) {
		notificationService.markAllAsRead(authentication.getName());
		return Map.of("message", "All notifications marked as read");
	}
}
