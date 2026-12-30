
package com.helphub.controller;

import com.helphub.dto.NgoReport;
import com.helphub.model.*;
import com.helphub.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NgoControllerTest {

    private static final String NGO_EMAIL = "ngo@example.test";
    private static final String VOLUNTEER_EMAIL = "volunteer@example.test";

    @Mock
    private AppUserRepository users;
    @Mock
    private HelpRequestRepository requests;
    @Mock
    private DonationRepository donations;
    @Mock
    private VolunteerTaskRepository tasks;
    @Mock
    private CampaignRepository campaigns;
    @Mock
    private NotificationRepository notifications;

    @InjectMocks
    private NgoController controller;

    @Test
    void bulkReadTargetsOnlyAuthenticatedRecipient() {
        when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.of(account(NGO_EMAIL, "NGO")));
        when(notifications.markUnreadAsRead(NGO_EMAIL)).thenReturn(3);
        assertEquals(Map.of("updated", 3), controller.readAllNotifications(principal(NGO_EMAIL)));
        verify(notifications).markUnreadAsRead(NGO_EMAIL);
    }

    @Test
    void bulkReadRejectsNonNgoAccounts() {
        when(users.findByEmail(VOLUNTEER_EMAIL)).thenReturn(Optional.of(account(VOLUNTEER_EMAIL, "VOLUNTEER")));
        var error = assertThrows(ResponseStatusException.class, () -> controller.readAllNotifications(principal(VOLUNTEER_EMAIL)));
        assertEquals(403, error.getStatusCode().value());
        verifyNoInteractions(notifications);
    }

    @Test
    void campaignContributionReportIgnoresCancelledAndOtherCampaigns() {
        when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.of(account(NGO_EMAIL, "NGO")));
        Campaign c = spy(new Campaign());
        when(c.getId()).thenReturn(3L);
        when(campaigns.findByCreatedByNgoEmailOrderByStartDateDesc(NGO_EMAIL)).thenReturn(List.of(c));

        Donation pending = new Donation();
        pending.setDonationType("Money");
        pending.setItemOrAmount("25.50");
        pending.setCampaignId(3L);

        Donation received = new Donation();
        received.setDonationType("Money");
        received.setItemOrAmount("10.00");
        received.setCampaignId(3L);
        received.setStatus("RECEIVED");

        Donation cancelled = new Donation();
        cancelled.setDonationType("Money");
        cancelled.setItemOrAmount("100");
        cancelled.setCampaignId(3L);
        cancelled.setStatus("CANCELLED");

        Donation other = new Donation();
        other.setDonationType("Money");
        other.setItemOrAmount("50");
        other.setCampaignId(4L);

        when(donations.findByNgoEmail(NGO_EMAIL)).thenReturn(List.of(pending, received, cancelled, other));

        var result = controller.campaignContributions(principal(NGO_EMAIL)).get(0);

        assertEquals(2, result.contributionCount());
        assertEquals(new BigDecimal("25.50"), result.pendingAmount());
        assertEquals(new BigDecimal("10.00"), result.receivedAmount());
        verify(donations, never()).findAll();
    }

    @Test
    void ngoCanAssignRegisteredAvailableVolunteerToApprovedRequest() {
        when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.of(account(NGO_EMAIL, "NGO")));
        when(users.findLockedByEmailAndRole(VOLUNTEER_EMAIL, "VOLUNTEER"))
                .thenReturn(Optional.of(account(VOLUNTEER_EMAIL, "VOLUNTEER")));

        HelpRequest request = spy(new HelpRequest());
        when(request.getId()).thenReturn(12L);
        request.setCategory("Food");
        request.setDescription("Food assistance");
        request.setLocation("North district");
        request.setStatus("APPROVED");
        request.setManagedByNgoEmail(NGO_EMAIL);

        when(requests.findLockedById(12L)).thenReturn(Optional.of(request));
        when(tasks.existsByHelpRequestId(12L)).thenReturn(false);
        when(tasks.existsByVolunteerEmailAndStatusIn(eq(VOLUNTEER_EMAIL), anyList())).thenReturn(false);
        when(tasks.save(any(VolunteerTask.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        VolunteerTask assigned = controller.assignVolunteerToRequest(
                12L, Map.of("volunteerEmail", VOLUNTEER_EMAIL), principal(NGO_EMAIL));

        assertEquals(VOLUNTEER_EMAIL, assigned.getVolunteerEmail());
        assertEquals(NGO_EMAIL, assigned.getAssignedNgoEmail());
        assertEquals(12L, assigned.getHelpRequestId());
        assertEquals(VOLUNTEER_EMAIL, request.getAssignedVolunteerEmail());
        assertEquals("ASSIGNED", assigned.getStatus());
    }

    @Test
    void campaignCreationValidatesDatesAndUsesAuthenticatedNgoOwnership() {
        when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.of(account(NGO_EMAIL, "NGO")));
        when(campaigns.save(any(Campaign.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Campaign campaign = new Campaign();
        campaign.setTitle("Community drive");
        campaign.setDescription("A community support campaign");
        campaign.setLocation("North district");
        campaign.setStartDate(LocalDate.now().plusDays(1));
        campaign.setEndDate(LocalDate.now().plusDays(3));

        Campaign created = controller.createCampaign(campaign, principal(NGO_EMAIL));

        assertEquals(NGO_EMAIL, created.getCreatedByNgoEmail());
        assertEquals("UPCOMING", created.getStatus());

        Campaign invalid = new Campaign();
        invalid.setTitle("Invalid dates");
        invalid.setDescription("Details");
        invalid.setLocation("North district");
        invalid.setStartDate(LocalDate.now().plusDays(2));
        invalid.setEndDate(LocalDate.now().plusDays(1));

        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> controller.createCampaign(invalid, principal(NGO_EMAIL)))
                .getStatusCode().value());
    }

    @Test
    void campaignCreationDoesNotUseClientOwnershipOrStatus() {
        when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.of(account(NGO_EMAIL, "NGO")));
        when(campaigns.save(any(Campaign.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Campaign submitted = new Campaign();
        submitted.setTitle(" Drive ");
        submitted.setDescription("Details");
        submitted.setLocation("Guntur");
        submitted.setStartDate(LocalDate.now());
        submitted.setEndDate(LocalDate.now().plusDays(1));
        submitted.setCreatedByNgoEmail("other@example.test");
        submitted.setStatus("COMPLETED");

        Campaign created = controller.createCampaign(submitted, principal(NGO_EMAIL));

        assertNotSame(submitted, created);
        assertEquals(NGO_EMAIL, created.getCreatedByNgoEmail());
        assertEquals("ACTIVE", created.getStatus());
        assertEquals("Drive", created.getTitle());
    }

    @Test
    void analyticsAggregateActualRequestsDonationsAndAssignedTasks() {
        when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.of(account(NGO_EMAIL, "NGO")));

        HelpRequest approved = new HelpRequest();
        approved.setStatus("APPROVED");

        HelpRequest pending = new HelpRequest();
        pending.setStatus("PENDING");
        pending.setManagedByNgoEmail(NGO_EMAIL);

        when(requests.findByStatusAndManagedByNgoEmailIsNull("PENDING")).thenReturn(List.of());
        when(requests.findByManagedByNgoEmail(NGO_EMAIL)).thenReturn(List.of(approved, pending));

        Donation money = new Donation();
        money.setDonationType("Money");
        money.setItemOrAmount("25.50");

        Donation books = new Donation();
        books.setDonationType("Books");
        books.setItemOrAmount("3 boxes");

        when(donations.findByNgoEmailIsNull()).thenReturn(List.of());
        when(donations.findByNgoEmail(NGO_EMAIL)).thenReturn(List.of(money, books));

        VolunteerTask completed = new VolunteerTask();
        completed.setStatus("COMPLETED");
        completed.setVolunteerEmail(VOLUNTEER_EMAIL);

        when(tasks.findByAssignedNgoEmail(NGO_EMAIL)).thenReturn(List.of(completed));

        NgoReport report = controller.reports(principal(NGO_EMAIL));

        assertEquals(2, report.totalRequests());
        assertEquals(1, report.approvedRequests());
        assertEquals(1, report.pendingRequests());
        assertEquals(2, report.totalDonations());
        assertEquals(new BigDecimal("25.50"), report.monetaryDonations());
        assertEquals(Map.of("Money", 1L, "Books", 1L), report.donationsByCategory());
        assertEquals(1, report.volunteerParticipants());
        assertEquals(1, report.completedVolunteerTasks());
    }

    @Test
    void ngoCanMarkOwnNotificationAsRead() {
        when(users.findByEmail(NGO_EMAIL))
                .thenReturn(Optional.of(account(NGO_EMAIL, "NGO")));

        Notification notification =
                new Notification(NGO_EMAIL, "Update", "New community request");

        when(notifications.findByIdAndRecipientEmail(5L, NGO_EMAIL))
                .thenReturn(Optional.of(notification));

        when(notifications.save(any(Notification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Notification result = controller.markNotificationRead(5L, principal(NGO_EMAIL));

        assertTrue(result.isRead());
        verify(notifications).save(notification);
    }

    @Test
    void ngoCannotMarkAnotherRecipientsNotificationAsRead() {
        when(users.findByEmail(NGO_EMAIL))
                .thenReturn(Optional.of(account(NGO_EMAIL, "NGO")));

        when(notifications.findByIdAndRecipientEmail(6L, NGO_EMAIL))
                .thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> controller.markNotificationRead(6L, principal(NGO_EMAIL)));

        assertEquals(404, error.getStatusCode().value());
        verify(notifications, never()).save(any(Notification.class));
    }
        @Test
    void ngoCanViewOnlyOwnNotifications() {
        when(users.findByEmail(NGO_EMAIL))
                .thenReturn(Optional.of(account(NGO_EMAIL, "NGO")));

        List<Notification> own = List.of(
                new Notification(NGO_EMAIL, "Update", "Request received"));

        when(notifications.findByRecipientEmailOrderByCreatedAtDesc(NGO_EMAIL))
                .thenReturn(own);

        assertEquals(own, controller.notifications(principal(NGO_EMAIL)));
    }

    @Test
    void missingAccountCannotAccessNotifications() {
        when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.empty());

        assertEquals(401, assertThrows(ResponseStatusException.class,
                () -> controller.notifications(principal(NGO_EMAIL)))
                .getStatusCode().value());

        verifyNoInteractions(notifications);
    }

    @Test
    void ngoCanViewVolunteersAndTheirAssignedTasks() {
        when(users.findByEmail(NGO_EMAIL))
                .thenReturn(Optional.of(account(NGO_EMAIL, "NGO")));

        AppUser volunteer = account(VOLUNTEER_EMAIL, "VOLUNTEER");
        when(users.findByRole("VOLUNTEER")).thenReturn(List.of(volunteer));

        VolunteerTask ownTask = new VolunteerTask();
        ownTask.setTitle("Food delivery");
        ownTask.setAssignedNgoEmail(NGO_EMAIL);
        ownTask.setStatus("ASSIGNED");

        VolunteerTask otherTask = new VolunteerTask();
        otherTask.setTitle("Other NGO task");
        otherTask.setAssignedNgoEmail("other@example.test");
        otherTask.setStatus("COMPLETED");

        when(tasks.findByVolunteerEmail(VOLUNTEER_EMAIL))
                .thenReturn(List.of(ownTask, otherTask));

        var result = controller.volunteers(principal(NGO_EMAIL));

        assertEquals(1, result.size());
        assertEquals(List.of("Food delivery"), result.get(0).assignedTasks());
        assertFalse(result.get(0).available());
    }

    @Test
    void ngoCanCompleteActiveCampaign() {
        when(users.findByEmail(NGO_EMAIL))
                .thenReturn(Optional.of(account(NGO_EMAIL, "NGO")));

        Campaign campaign = new Campaign();
        campaign.setStartDate(LocalDate.now().minusDays(2));
        campaign.setEndDate(LocalDate.now().plusDays(2));
        campaign.setStatus("ACTIVE");

        when(campaigns.findByIdAndCreatedByNgoEmail(20L, NGO_EMAIL))
                .thenReturn(Optional.of(campaign));
        when(campaigns.save(campaign)).thenReturn(campaign);

        Campaign result = controller.updateCampaignStatus(
                20L, "COMPLETED", principal(NGO_EMAIL));

        assertEquals("COMPLETED", result.getStatus());
        verify(campaigns).save(campaign);
    }

    @Test
    void ngoCannotApplyInvalidCampaignStatusTransition() {
        when(users.findByEmail(NGO_EMAIL))
                .thenReturn(Optional.of(account(NGO_EMAIL, "NGO")));

        Campaign campaign = new Campaign();
        campaign.setStartDate(LocalDate.now().plusDays(2));
        campaign.setEndDate(LocalDate.now().plusDays(5));
        campaign.setStatus("UPCOMING");

        when(campaigns.findByIdAndCreatedByNgoEmail(21L, NGO_EMAIL))
                .thenReturn(Optional.of(campaign));

        assertEquals(409, assertThrows(ResponseStatusException.class,
                () -> controller.updateCampaignStatus(
                        21L, "COMPLETED", principal(NGO_EMAIL)))
                .getStatusCode().value());

        verify(campaigns, never()).save(any(Campaign.class));
    }

    private AppUser account(String email, String role) {
        AppUser user = new AppUser();
        user.setEmail(email);
        user.setFullName("Test account");
        user.setRole(role);
        return user;
    }

    private Principal principal(String email) {
        return () -> email;
    }

@Test
void assignTaskRejectsTaskAlreadyAssignedToAnotherNgo() {
    when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.of(account(NGO_EMAIL, "NGO")));

    VolunteerTask task = new VolunteerTask();
    task.setStatus("AVAILABLE");
    task.setAssignedNgoEmail("other@example.test");
    when(tasks.findLockedById(30L)).thenReturn(Optional.of(task));

    assertEquals(409, assertThrows(ResponseStatusException.class,
            () -> controller.assignVolunteerToTask(30L,
                    Map.of("volunteerEmail", VOLUNTEER_EMAIL), principal(NGO_EMAIL)))
            .getStatusCode().value());
}

@Test
void assignTaskRejectsVolunteerWithActiveAssignment() {
    when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.of(account(NGO_EMAIL, "NGO")));
    when(users.findLockedByEmailAndRole(VOLUNTEER_EMAIL, "VOLUNTEER"))
            .thenReturn(Optional.of(account(VOLUNTEER_EMAIL, "VOLUNTEER")));

    VolunteerTask task = new VolunteerTask();
    task.setStatus("AVAILABLE");
    when(tasks.findLockedById(31L)).thenReturn(Optional.of(task));
    when(tasks.existsByVolunteerEmailAndStatusIn(eq(VOLUNTEER_EMAIL), anyList()))
            .thenReturn(true);

    assertEquals(409, assertThrows(ResponseStatusException.class,
            () -> controller.assignVolunteerToTask(31L,
                    Map.of("volunteerEmail", VOLUNTEER_EMAIL), principal(NGO_EMAIL)))
            .getStatusCode().value());
}

@Test
void createProgramRejectsInvalidInput() {
    when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.of(account(NGO_EMAIL, "NGO")));

    VolunteerTask submitted = new VolunteerTask();
    submitted.setTitle(" ");
    submitted.setDescription("Details");
    submitted.setLocation("Guntur");

    assertEquals(400, assertThrows(ResponseStatusException.class,
            () -> controller.createProgram(submitted, principal(NGO_EMAIL)))
            .getStatusCode().value());
    verify(tasks, never()).save(any(VolunteerTask.class));
}


@Test
void reportExcludesCancelledDonationsFromMonetaryTotal() {
    when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.of(account(NGO_EMAIL, "NGO")));
    when(requests.findByStatusAndManagedByNgoEmailIsNull("PENDING")).thenReturn(List.of());
    when(requests.findByStatusAndManagedByNgoEmailIsNull("APPROVED")).thenReturn(List.of());
    when(requests.findByManagedByNgoEmail(NGO_EMAIL)).thenReturn(List.of());

    Donation active = new Donation();
    active.setDonationType("Money");
    active.setItemOrAmount("50.00");

    Donation cancelled = new Donation();
    cancelled.setDonationType("Money");
    cancelled.setItemOrAmount("100.00");
    cancelled.setStatus("CANCELLED");

    when(donations.findByNgoEmailIsNull()).thenReturn(List.of());
    when(donations.findByNgoEmail(NGO_EMAIL)).thenReturn(List.of(active, cancelled));
    when(tasks.findByAssignedNgoEmail(NGO_EMAIL)).thenReturn(List.of());

    NgoReport report = controller.reports(principal(NGO_EMAIL));

    assertEquals(new BigDecimal("50.00"), report.monetaryDonations());
}

@Test
void assignRequestRejectsAlreadyAssignedRequest() {
    when(users.findByEmail(NGO_EMAIL)).thenReturn(Optional.of(account(NGO_EMAIL, "NGO")));

    HelpRequest request = new HelpRequest();
    request.setStatus("APPROVED");
    request.setManagedByNgoEmail(NGO_EMAIL);
    request.setAssignedVolunteerEmail(VOLUNTEER_EMAIL);

    when(requests.findLockedById(40L)).thenReturn(Optional.of(request));

    assertEquals(409, assertThrows(ResponseStatusException.class,
            () -> controller.assignVolunteerToRequest(40L,
                    Map.of("volunteerEmail", VOLUNTEER_EMAIL), principal(NGO_EMAIL)))
            .getStatusCode().value());
}

}
