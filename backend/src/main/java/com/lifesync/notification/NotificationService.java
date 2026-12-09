package com.lifesync.notification;

import com.lifesync.exception.ResourceNotFoundException;
import com.lifesync.user.Role;
import com.lifesync.user.User;
import com.lifesync.user.UserRepository;
import com.lifesync.user.AccountStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final FcmService fcmService;

    public NotificationService(
            NotificationRepository notificationRepository,
            UserRepository userRepository,
            SimpMessagingTemplate messagingTemplate,
            FcmService fcmService
    ) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.messagingTemplate = messagingTemplate;
        this.fcmService = fcmService;
    }

    @Transactional
    public NotificationDto notifyUser(
            User user,
            String title,
            String message,
            NotificationType type,
            String referenceType,
            Long referenceId,
            String actionUrl
    ) {
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType(type);
        notification.setReferenceType(referenceType);
        notification.setReferenceId(referenceId);
        notification.setActionUrl(actionUrl);
        notification.setRead(false);

        Notification saved = notificationRepository.save(notification);
        NotificationDto dto = NotificationDto.from(saved);

        try {
            messagingTemplate.convertAndSend("/topic/notifications/" + user.getId(), dto);
        } catch (Exception ex) {
            log.debug("WebSocket push skipped for user {}: {}", user.getId(), ex.getMessage());
        }
        fcmService.sendPushIfConfigured(user.getFcmToken(), title, message, actionUrl);
        return dto;
    }

    @Transactional
    public void notifyAdmins(
            String title,
            String message,
            NotificationType type,
            String referenceType,
            Long referenceId,
            String actionUrl
    ) {
        List<User> admins = userRepository.findByRoleAndAccountStatus(Role.ADMIN, AccountStatus.ACTIVE);
        for (User admin : admins) {
            notifyUser(admin, title, message, type, referenceType, referenceId, actionUrl);
        }
    }

    public Page<NotificationDto> getUserNotifications(Long userId, Pageable pageable) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable)
                .map(NotificationDto::from);
    }

    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public NotificationDto markAsRead(Long userId, Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .filter(n -> n.getUser().getId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found."));
        notification.setRead(true);
        return NotificationDto.from(notificationRepository.save(notification));
    }

    @Transactional
    public int markAllAsRead(Long userId) {
        List<Notification> unread = notificationRepository.findByUserIdAndReadFalse(userId);
        for (Notification n : unread) {
            n.setRead(true);
        }
        notificationRepository.saveAll(unread);
        return unread.size();
    }
}
