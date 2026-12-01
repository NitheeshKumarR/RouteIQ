package com.logistics.routeiq.operations.service;

import com.logistics.routeiq.config.AdminAccount;
import com.logistics.routeiq.model.User;
import com.logistics.routeiq.model.UserRole;
import com.logistics.routeiq.operations.dto.Member4Dtos.NotificationDto;
import com.logistics.routeiq.operations.model.Notification;
import com.logistics.routeiq.operations.repository.NotificationRepository;
import com.logistics.routeiq.repository.UserRepository;
import java.util.HashSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

	private final NotificationRepository notificationRepository;
	private final UserRepository userRepository;

	public NotificationService(NotificationRepository notificationRepository, UserRepository userRepository) {
		this.notificationRepository = notificationRepository;
		this.userRepository = userRepository;
	}

	@Transactional
	public void notifyUser(Long recipientUserId, String title, String message, String category,
			String severity, String relatedEntityType, Long relatedEntityId, String targetRoute) {
		if (recipientUserId == null) return;
		notificationRepository.save(new Notification(
				recipientUserId, title, message, category, severity,
				relatedEntityType, relatedEntityId, targetRoute));
	}

	@Transactional
	public void notifyAdmins(String title, String message, String category,
			String severity, String relatedEntityType, Long relatedEntityId, String targetRoute) {
		Set<Long> adminIds = new HashSet<>();
		adminIds.add(0L); // Bootstrap admin
		userRepository.findAll().stream()
				.filter(u -> u.getRole() == UserRole.ADMIN && u.isEnabled())
				.forEach(u -> adminIds.add(u.getId()));
		for (Long adminId : adminIds) {
			notifyUser(adminId, title, message, category, severity, relatedEntityType, relatedEntityId, targetRoute);
		}
	}

	public List<NotificationDto> getNotificationsForUser(String username) {
		Long userId = resolveUserId(username);
		return notificationRepository.findByRecipientUserIdOrderByCreatedAtDesc(userId).stream()
				.map(NotificationService::toDto)
				.toList();
	}

	public long getUnreadCount(String username) {
		return notificationRepository.countByRecipientUserIdAndReadFalse(resolveUserId(username));
	}

	@Transactional
	public NotificationDto markAsRead(Long notificationId, String username) {
		Long userId = resolveUserId(username);
		Notification notif = notificationRepository.findById(notificationId)
				.orElseThrow(() -> new NoSuchElementException("Notification not found: " + notificationId));
		if (!notif.getRecipientUserId().equals(userId)) {
			throw new AccessDeniedException("Cannot modify another user's notification");
		}
		notif.setRead(true);
		return toDto(notificationRepository.save(notif));
	}

	@Transactional
	public void markAllAsRead(String username) {
		Long userId = resolveUserId(username);
		List<Notification> list = notificationRepository.findByRecipientUserIdOrderByCreatedAtDesc(userId);
		for (Notification n : list) {
			if (!n.isRead()) {
				n.setRead(true);
				notificationRepository.save(n);
			}
		}
	}

	public Long resolveUserId(String username) {
		if (AdminAccount.USERNAME.equalsIgnoreCase(username)) return 0L;
		return userRepository.findByUsernameIgnoreCase(username)
				.map(User::getId)
				.orElseThrow(() -> new AccessDeniedException("User not found"));
	}

	public static NotificationDto toDto(Notification n) {
		return new NotificationDto(
				n.getId(), n.getTitle(), n.getMessage(), n.getCategory(), n.getSeverity(),
				n.getRelatedEntityType(), n.getRelatedEntityId(), n.getTargetRoute(),
				n.isRead(), n.getCreatedAt());
	}
}
