package com.helphub.service;

import com.helphub.model.AppUser;
import com.helphub.model.Notification;
import com.helphub.repository.AppUserRepository;
import com.helphub.repository.NotificationRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NgoNotificationService {

    private final AppUserRepository users;
    private final NotificationRepository notifications;

    public NgoNotificationService(
            AppUserRepository users,
            NotificationRepository notifications) {
        this.users = users;
        this.notifications = notifications;
    }

    public void notifyAllNgos(String title, String message) {
        List<Notification> items = users.findByRole("NGO").stream()
                .map(ngo -> new Notification(ngo.getEmail(), title, message))
                .toList();
        notifications.saveAll(items);
    }

    public void notifyNgo(String email, String title, String message) {
        users.findByEmailAndRole(email, "NGO").ifPresent(ngo ->
                notifications.save(new Notification(ngo.getEmail(), title, message)));
    }
}
