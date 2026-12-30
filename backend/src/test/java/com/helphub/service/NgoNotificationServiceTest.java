package com.helphub.service;

import com.helphub.model.AppUser;
import com.helphub.model.Notification;
import com.helphub.repository.AppUserRepository;
import com.helphub.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

class NgoNotificationServiceTest {

    private AppUserRepository users;
    private NotificationRepository notifications;
    private NgoNotificationService service;

    @BeforeEach
    void setUp() {
        users = mock(AppUserRepository.class);
        notifications = mock(NotificationRepository.class);
        service = new NgoNotificationService(users, notifications);
    }

    private AppUser ngo(String email) {
        AppUser user = new AppUser();
        user.setEmail(email);
        user.setRole("NGO");
        return user;
    }

    @Test
    void notifyAllNgosSavesNotificationForEveryNgo() {
        when(users.findByRole("NGO"))
                .thenReturn(List.of(ngo("one@test.com"), ngo("two@test.com")));

        service.notifyAllNgos("Help needed", "Food distribution");

        verify(notifications).saveAll(argThat(items -> {
            List<Notification> saved = new ArrayList<>();
            items.forEach(saved::add);

            return saved.size() == 2
                    && saved.stream().anyMatch(n ->
                    n.getRecipientEmail().equals("one@test.com"))
                    && saved.stream().anyMatch(n ->
                    n.getRecipientEmail().equals("two@test.com"));
        }));
    }

    @Test
    void notifyAllNgosSavesEmptyIterableWhenNoNgosExist() {
        when(users.findByRole("NGO")).thenReturn(List.of());

        service.notifyAllNgos("Update", "Community update");

        verify(notifications).saveAll(argThat(items ->
                !items.iterator().hasNext()));
    }

    @Test
    void notifyNgoSavesNotificationWhenNgoExists() {
        when(users.findByEmailAndRole("ngo@test.com", "NGO"))
                .thenReturn(Optional.of(ngo("ngo@test.com")));

        service.notifyNgo("ngo@test.com", "New request", "Please help");

        verify(notifications).save(argThat(n ->
                n.getRecipientEmail().equals("ngo@test.com")
                        && n.getTitle().equals("New request")
                        && n.getMessage().equals("Please help")
        ));
    }

    @Test
    void notifyNgoDoesNotSaveWhenNgoDoesNotExist() {
        when(users.findByEmailAndRole("missing@test.com", "NGO"))
                .thenReturn(Optional.empty());

        service.notifyNgo("missing@test.com", "Update", "Message");

        verify(notifications, never()).save(any(Notification.class));
    }
    @Test
void notifyAllNgosUsesSameTitleAndMessageForEveryNgo() {
    when(users.findByRole("NGO"))
            .thenReturn(List.of(ngo("one@test.com"), ngo("two@test.com")));

    service.notifyAllNgos("Urgent Help", "Food required");

    verify(users).findByRole("NGO");
    verify(notifications).saveAll(argThat(items -> {
        List<Notification> saved = new ArrayList<>();
        items.forEach(saved::add);

        return saved.size() == 2
                && saved.stream().allMatch(n ->
                "Urgent Help".equals(n.getTitle())
                        && "Food required".equals(n.getMessage()));
    }));
}
}
