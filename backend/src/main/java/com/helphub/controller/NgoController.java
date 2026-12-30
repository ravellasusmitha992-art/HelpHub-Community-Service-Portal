package com.helphub.controller;

import com.helphub.dto.NgoReport;
import com.helphub.dto.CampaignContributionSummary;
import com.helphub.dto.NgoVolunteerSummary;
import com.helphub.model.*;
import com.helphub.repository.*;
import com.helphub.validation.CampaignInput;
import com.helphub.validation.CampaignWindow;
import com.helphub.validation.VolunteerAvailability;
import com.helphub.validation.VolunteerTaskInput;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/ngo")
public class NgoController {


    private final AppUserRepository users;
    private final HelpRequestRepository requests;
    private final DonationRepository donations;
    private final VolunteerTaskRepository tasks;
    private final CampaignRepository campaigns;
    private final NotificationRepository notifications;

    public NgoController(
            AppUserRepository users,
            HelpRequestRepository requests,
            DonationRepository donations,
            VolunteerTaskRepository tasks,
            CampaignRepository campaigns,
            NotificationRepository notifications) {
        this.users = users;
        this.requests = requests;
        this.donations = donations;
        this.tasks = tasks;
        this.campaigns = campaigns;
        this.notifications = notifications;
    }

    @GetMapping("/volunteers")
    public List<NgoVolunteerSummary> volunteers(Principal principal) {
        AppUser ngo = requireNgo(principal);
        return users.findByRole("VOLUNTEER").stream()
                .map(volunteer -> {
                    List<VolunteerTask> volunteerTasks =
                            tasks.findByVolunteerEmail(volunteer.getEmail());
                    List<String> assignedTaskNames = volunteerTasks.stream()
                            .filter(task -> ngo.getEmail().equals(task.getAssignedNgoEmail()))
                            .map(VolunteerTask::getTitle)
                            .toList();
                    boolean available = volunteerTasks.stream()
                            .noneMatch(task -> VolunteerAvailability.isActive(task.getStatus()));
                    return new NgoVolunteerSummary(
                            volunteer.getEmail(), volunteer.getFullName(), assignedTaskNames, available);
                })
                .toList();
    }

    @PostMapping("/requests/{id}/assign-volunteer")
    @Transactional
    public VolunteerTask assignVolunteerToRequest(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            Principal principal) {
        AppUser ngo = requireNgo(principal);
        HelpRequest request = requests.findLockedById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (request.getManagedByNgoEmail() != null && !ngo.getEmail().equals(request.getManagedByNgoEmail())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (!"APPROVED".equals(request.getStatus())
                || request.getAssignedVolunteerEmail() != null
                || tasks.existsByHelpRequestId(request.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Only an unassigned approved request can receive a volunteer.");
        }
        if (body == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a registered volunteer.");
        AppUser volunteer = availableVolunteer(body.get("volunteerEmail"));
        VolunteerTask task = new VolunteerTask();
        task.setTitle(request.getCategory() + " support");
        task.setDescription(request.getDescription());
        task.setLocation(request.getLocation());
        task.setHelpRequestId(request.getId());
        assign(task, volunteer, ngo);
        VolunteerTask saved = tasks.save(task);
        request.setManagedByNgoEmail(ngo.getEmail());
        request.setAssignedVolunteerEmail(volunteer.getEmail());
        requests.save(request);
        return saved;
    }

    @PostMapping("/tasks/{id}/assign-volunteer")
    @Transactional
    public VolunteerTask assignVolunteerToTask(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            Principal principal) {
        AppUser ngo = requireNgo(principal);
        VolunteerTask task = tasks.findLockedById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!"AVAILABLE".equals(task.getStatus())
                || task.getVolunteerEmail() != null
                || (task.getAssignedNgoEmail() != null && !ngo.getEmail().equals(task.getAssignedNgoEmail()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This task is not available to assign.");
        }
        if (body == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a registered volunteer.");
        AppUser volunteer = availableVolunteer(body.get("volunteerEmail"));
        assign(task, volunteer, ngo);
        return tasks.save(task);
    }

    @PostMapping("/programs")
    @Transactional
    public VolunteerTask createProgram(@RequestBody VolunteerTask submitted, Principal principal) {
        AppUser ngo = requireNgo(principal);
        if (submitted == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Program details are required.");
        final VolunteerTaskInput input;
        try {
            input = VolunteerTaskInput.from(submitted.getTitle(), submitted.getDescription(), submitted.getLocation(), null);
        } catch (IllegalArgumentException invalid) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, invalid.getMessage());
        }
        VolunteerTask task = new VolunteerTask();
        task.setTitle(input.title());
        task.setDescription(input.description());
        task.setLocation(input.location());
        task.setAssignedNgoEmail(ngo.getEmail());
        task.setStatus("AVAILABLE");
        return tasks.save(task);
    }

    @GetMapping("/campaigns")
    @Transactional
    public List<Campaign> campaigns(Principal principal) {
        AppUser ngo = requireNgo(principal);
        List<Campaign> ownCampaigns =
                campaigns.findByCreatedByNgoEmailOrderByStartDateDesc(ngo.getEmail());
        ownCampaigns.forEach(this::refreshCampaignStatus);
        return ownCampaigns;
    }

    @PostMapping("/campaigns")
    public Campaign createCampaign(@RequestBody Campaign campaign, Principal principal) {
        AppUser ngo = requireNgo(principal);
        if (campaign == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Campaign details are required.");
        }
        final CampaignInput input;
        try {
            input = CampaignInput.from(campaign.getTitle(),campaign.getDescription(),campaign.getLocation(),
                    campaign.getStartDate(),campaign.getEndDate());
        } catch (IllegalArgumentException invalid) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, invalid.getMessage());
        }
        Campaign created = new Campaign();
        created.setTitle(input.title());
        created.setDescription(input.description());
        created.setLocation(input.location());
        created.setStartDate(input.startDate());
        created.setEndDate(input.endDate());
        created.setCreatedByNgoEmail(ngo.getEmail());
        created.setStatus(initialCampaignStatus(created));
        return campaigns.save(created);
    }

    @PatchMapping("/campaigns/{id}/status")
    @Transactional
    public Campaign updateCampaignStatus(
            @PathVariable Long id,
            @RequestParam String status,
            Principal principal) {
        AppUser ngo = requireNgo(principal);
        Campaign campaign = campaigns.findByIdAndCreatedByNgoEmail(id, ngo.getEmail())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        refreshCampaignStatus(campaign);
        if (status.equals(campaign.getStatus())) {
            return campaign;
        }
        boolean valid = "UPCOMING".equals(campaign.getStatus())
                    && "ACTIVE".equals(status)
                    && !campaign.getStartDate().isAfter(LocalDate.now())
                    && !campaign.getEndDate().isBefore(LocalDate.now())
                || "ACTIVE".equals(campaign.getStatus()) && "COMPLETED".equals(status);
        if (!valid) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Invalid campaign status transition.");
        }
        campaign.setStatus(status);
        return campaigns.save(campaign);
    }

    @GetMapping("/campaigns/contributions")
    @Transactional(readOnly = true)
    public List<CampaignContributionSummary> campaignContributions(Principal principal) {
        AppUser ngo=requireNgo(principal);
        List<Donation> assigned=donations.findByNgoEmail(ngo.getEmail());
        return campaigns.findByCreatedByNgoEmailOrderByStartDateDesc(ngo.getEmail()).stream()
                .map(campaign -> CampaignContributionSummary.from(campaign.getId(),assigned))
                .toList();
    }

    @GetMapping("/reports")
    public NgoReport reports(Principal principal) {
        AppUser ngo = requireNgo(principal);
        List<HelpRequest> ngoRequests = requestsFor(ngo);
        List<Donation> ngoDonations = donationsFor(ngo);
        List<VolunteerTask> ngoTasks = tasks.findByAssignedNgoEmail(ngo.getEmail());

        BigDecimal monetaryTotal = ngoDonations.stream()
                .filter(donation -> !"CANCELLED".equals(donation.getStatus()))
                .map(Donation::getAmount)
                .filter(amount -> amount != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        Map<String, Long> donationsByCategory = ngoDonations.stream()
                .collect(Collectors.groupingBy(
                        donation -> donation.getDonationType() == null
                                ? "Uncategorized"
                                : donation.getDonationType(),
                        LinkedHashMap::new,
                        Collectors.counting()));
        long participatingVolunteers = ngoTasks.stream()
                .map(VolunteerTask::getVolunteerEmail)
                .filter(email -> email != null)
                .distinct()
                .count();

        return new NgoReport(
                ngoRequests.size(),
                countRequests(ngoRequests, "APPROVED"),
                countRequests(ngoRequests, "PENDING"),
                countRequests(ngoRequests, "COMPLETED"),
                countRequests(ngoRequests, "REJECTED"),
                ngoDonations.size(),
                monetaryTotal,
                donationsByCategory,
                participatingVolunteers,
                ngoTasks.size(),
                ngoTasks.stream().filter(task -> "COMPLETED".equals(task.getStatus())).count());
    }

    @GetMapping("/notifications")
    public List<Notification> notifications(Principal principal) {
        AppUser ngo = requireNgo(principal);
        return notifications.findByRecipientEmailOrderByCreatedAtDesc(ngo.getEmail());
    }

    @PatchMapping("/notifications/read-all")
    @Transactional
    public Map<String, Integer> readAllNotifications(Principal principal) {
        AppUser ngo = requireNgo(principal);
        return Map.of("updated", notifications.markUnreadAsRead(ngo.getEmail()));
    }

    @PatchMapping("/notifications/{id}/read")
    public Notification markNotificationRead(@PathVariable Long id, Principal principal) {
        AppUser ngo = requireNgo(principal);
        Notification notification = notifications
                .findByIdAndRecipientEmail(id, ngo.getEmail())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        notification.setRead(true);
        return notifications.save(notification);
    }

    private List<HelpRequest> requestsFor(AppUser ngo) {
        List<HelpRequest> visible =
                new ArrayList<>(requests.findByStatusAndManagedByNgoEmailIsNull("PENDING"));
        visible.addAll(requests.findByStatusAndManagedByNgoEmailIsNull("APPROVED"));
        visible.addAll(requests.findByManagedByNgoEmail(ngo.getEmail()));
        return visible;
    }

    private List<Donation> donationsFor(AppUser ngo) {
        List<Donation> visible = new ArrayList<>(donations.findByNgoEmailIsNull());
        visible.addAll(donations.findByNgoEmail(ngo.getEmail()));
        return visible;
    }

    private long countRequests(List<HelpRequest> items, String status) {
        return items.stream().filter(request -> status.equals(request.getStatus())).count();
    }

    private AppUser availableVolunteer(String email) {
        if (email == null || email.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a registered volunteer.");
        AppUser volunteer = users.findLockedByEmailAndRole(email, "VOLUNTEER")
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Choose a registered volunteer."));
        if (tasks.existsByVolunteerEmailAndStatusIn(volunteer.getEmail(), VolunteerAvailability.ACTIVE)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "This volunteer already has an active assignment.");
        }
        return volunteer;
    }

    private void assign(VolunteerTask task, AppUser volunteer, AppUser ngo) {
        task.setVolunteerEmail(volunteer.getEmail());
        task.setVolunteerName(volunteer.getFullName());
        task.setAssignedNgoEmail(ngo.getEmail());
        task.setAssignedAt(Instant.now());
        task.setStatus("ASSIGNED");
    }

    private String initialCampaignStatus(Campaign campaign) {
        return CampaignWindow.initialStatus(campaign.getStartDate(),campaign.getEndDate(),LocalDate.now());
    }

    private void refreshCampaignStatus(Campaign campaign) {
        LocalDate today = LocalDate.now();
        if (!"COMPLETED".equals(campaign.getStatus())
                && campaign.getEndDate().isBefore(today)) {
            campaign.setStatus("COMPLETED");
            campaigns.save(campaign);
        } else if ("UPCOMING".equals(campaign.getStatus())
                && !campaign.getStartDate().isAfter(today)) {
            campaign.setStatus("ACTIVE");
            campaigns.save(campaign);
        }
    }

    private AppUser requireNgo(Principal principal) {
        AppUser actor = user(principal);
        if (!"NGO".equals(actor.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return actor;
    }

    private AppUser user(Principal principal) {
        return users.findByEmail(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}

