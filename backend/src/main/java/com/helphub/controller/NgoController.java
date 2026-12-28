package com.helphub.controller;

import com.helphub.dto.NgoReport;
import com.helphub.dto.NgoVolunteerSummary;
import com.helphub.model.*;
import com.helphub.repository.*;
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
@CrossOrigin(origins = "http://localhost:5173")
public class NgoController {

    private static final List<String> ACTIVE_TASK_STATUSES = List.of("ASSIGNED", "IN_PROGRESS");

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
                            .noneMatch(task -> ACTIVE_TASK_STATUSES.contains(task.getStatus()));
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
        if (!ngo.getEmail().equals(request.getManagedByNgoEmail())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (!"APPROVED".equals(request.getStatus())
                || request.getAssignedVolunteerEmail() != null
                || tasks.existsByHelpRequestId(request.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Only an unassigned approved request can receive a volunteer.");
        }
        AppUser volunteer = availableVolunteer(body.get("volunteerEmail"));
        VolunteerTask task = new VolunteerTask();
        task.setTitle(request.getCategory() + " support");
        task.setDescription(request.getDescription());
        task.setLocation(request.getLocation());
        task.setHelpRequestId(request.getId());
        assign(task, volunteer, ngo);
        VolunteerTask saved = tasks.save(task);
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
                || task.getAssignedNgoEmail() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This task is not available to assign.");
        }
        AppUser volunteer = availableVolunteer(body.get("volunteerEmail"));
        assign(task, volunteer, ngo);
        return tasks.save(task);
    }

    @GetMapping("/campaigns")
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
        validateCampaign(campaign);
        campaign.setCreatedByNgoEmail(ngo.getEmail());
        campaign.setStatus(initialCampaignStatus(campaign));
        return campaigns.save(campaign);
    }

    @PatchMapping("/campaigns/{id}/status")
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

    @GetMapping("/reports")
    public NgoReport reports(Principal principal) {
        AppUser ngo = requireNgo(principal);
        List<HelpRequest> ngoRequests = requestsFor(ngo);
        List<Donation> ngoDonations = donationsFor(ngo);
        List<VolunteerTask> ngoTasks = tasks.findByAssignedNgoEmail(ngo.getEmail());

        BigDecimal monetaryTotal = ngoDonations.stream()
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
        AppUser volunteer = users.findLockedByEmailAndRole(email, "VOLUNTEER")
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Choose a registered volunteer."));
        if (tasks.existsByVolunteerEmailAndStatusIn(volunteer.getEmail(), ACTIVE_TASK_STATUSES)) {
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

    private void validateCampaign(Campaign campaign) {
        if (campaign.getTitle() == null
                || campaign.getTitle().isBlank()
                || campaign.getTitle().length() > 150
                || campaign.getDescription() == null
                || campaign.getDescription().isBlank()
                || campaign.getDescription().length() > 4000
                || campaign.getLocation() == null
                || campaign.getLocation().isBlank()
                || campaign.getLocation().length() > 255
                || campaign.getStartDate() == null
                || campaign.getEndDate() == null
                || campaign.getEndDate().isBefore(campaign.getStartDate())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Enter campaign details with a valid date range.");
        }
        campaign.setTitle(campaign.getTitle().trim());
        campaign.setDescription(campaign.getDescription().trim());
        campaign.setLocation(campaign.getLocation().trim());
    }

    private String initialCampaignStatus(Campaign campaign) {
        LocalDate today = LocalDate.now();
        if (campaign.getEndDate().isBefore(today)) {
            return "COMPLETED";
        }
        return campaign.getStartDate().isAfter(today) ? "UPCOMING" : "ACTIVE";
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
