package com.logistics.routeiq.operations.repository;

import com.logistics.routeiq.operations.model.Notification;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
	List<Notification> findByRecipientUserIdOrderByCreatedAtDesc(Long recipientUserId);
	List<Notification> findTop20ByRecipientUserIdOrderByCreatedAtDesc(Long recipientUserId);
	long countByRecipientUserIdAndReadFalse(Long recipientUserId);
}
