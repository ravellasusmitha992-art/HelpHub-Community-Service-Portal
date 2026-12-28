package com.helphub.controller;

import com.helphub.model.AppUser;
import com.helphub.model.VolunteerTask;
import com.helphub.repository.AppUserRepository;
import com.helphub.repository.VolunteerTaskRepository;
import com.helphub.service.NgoNotificationService;
import com.helphub.service.VolunteerCertificateGenerator;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/tasks")
@CrossOrigin(origins = "http://localhost:5173")
public class VolunteerTaskController {

    private final VolunteerTaskRepository tasks;
    private final AppUserRepository users;
    private final VolunteerCertificateGenerator certificates;
    private final NgoNotificationService ngoNotifications;

    public VolunteerTaskController(
            VolunteerTaskRepository tasks,
            AppUserRepository users,
            VolunteerCertificateGenerator certificates,
            NgoNotificationService ngoNotifications) {
        this.tasks = tasks;
        this.users = users;
        this.certificates = certificates;
        this.ngoNotifications = ngoNotifications;
    }

    @GetMapping
    public List<VolunteerTask> all(Principal principal) {
        AppUser actor = user(principal);
        if (!"VOLUNTEER".equals(actor.getRole())) {
            if ("NGO".equals(actor.getRole())) {
                List<VolunteerTask> visible =
                        new ArrayList<>(tasks.findByStatusAndVolunteerEmailIsNullAndAssignedNgoEmailIsNull("AVAILABLE"));
                visible.addAll(tasks.findByAssignedNgoEmail(actor.getEmail()));
                return visible;
            }
            return tasks.findAll();
        }
        migrateUniqueNamedAssignments(actor);
        List<VolunteerTask> visibleTasks =
                new ArrayList<>(tasks.findByStatusAndVolunteerEmailIsNull("AVAILABLE"));
        visibleTasks.addAll(tasks.findByVolunteerEmail(actor.getEmail()));
        return visibleTasks;
    }

    @PostMapping
    public VolunteerTask add(@RequestBody VolunteerTask task, Principal principal) {
        AppUser creator = user(principal);
        if (!"ADMIN".equals(creator.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        task.setVolunteerEmail(null);
        task.setAssignedNgoEmail(null);
        task.setHelpRequestId(null);
        task.setAssignedAt(null);
        task.setStartedAt(null);
        task.setCompletedAt(null);
        task.setStatus("AVAILABLE");
        String volunteerName = task.getVolunteerName() == null ? "" : task.getVolunteerName().trim();
        task.setVolunteerName(volunteerName.isEmpty() ? null : volunteerName);
        if (!volunteerName.isEmpty()) {
            List<AppUser> matches = users.findByFullNameAndRole(volunteerName, "VOLUNTEER");
            if (matches.size() == 1) {
                task.setVolunteerEmail(matches.get(0).getEmail());
                task.setStatus("ASSIGNED");
                task.setAssignedAt(Instant.now());
            }
        }
        return tasks.save(task);
    }

    @PostMapping("/{id}/accept")
    @Transactional
    public VolunteerTask accept(@PathVariable Long id, Principal principal) {
        AppUser volunteer = requireVolunteer(principal);
        VolunteerTask task = updateableTask(id);
        if (!"AVAILABLE".equals(task.getStatus()) || task.getVolunteerEmail() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This task is not available to accept.");
        }
        task.setVolunteerEmail(volunteer.getEmail());
        task.setVolunteerName(volunteer.getFullName());
        task.setAssignedAt(Instant.now());
        task.setStatus("ASSIGNED");
        VolunteerTask saved = tasks.save(task);
        notifyNgoTaskUpdate(saved, "A volunteer accepted task #" + saved.getId() + ".");
        return saved;
    }

    @PatchMapping("/{id}/status")
    @Transactional
    public VolunteerTask status(
            @PathVariable Long id,
            @RequestParam String status,
            Principal principal) {
        AppUser actor = user(principal);
        VolunteerTask task = "VOLUNTEER".equals(actor.getRole())
                ? updateableTask(id)
                : task(id);
        if ("VOLUNTEER".equals(actor.getRole())) {
            if (!actor.getEmail().equals(task.getVolunteerEmail())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            }
            if ("ASSIGNED".equals(task.getStatus()) && "IN_PROGRESS".equals(status)) {
                task.setStartedAt(Instant.now());
            } else if ("IN_PROGRESS".equals(task.getStatus()) && "COMPLETED".equals(status)) {
                if (task.getStartedAt() == null) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT, "Task start time is missing; service hours cannot be calculated.");
                }
                task.setCompletedAt(Instant.now());
            } else {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Invalid task status transition.");
            }
            task.setStatus(status);
            VolunteerTask saved = tasks.save(task);
            notifyNgoTaskUpdate(
                    saved,
                    "Task #" + saved.getId() + " is now " + status.toLowerCase() + ".");
            return saved;
        }
        task.setStatus(status);
        return tasks.save(task);
    }

    @GetMapping("/{id}/certificate")
    public ResponseEntity<byte[]> certificate(@PathVariable Long id, Principal principal) {
        AppUser volunteer = requireVolunteer(principal);
        VolunteerTask task = task(id);
        if (!volunteer.getEmail().equals(task.getVolunteerEmail())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        if (!"COMPLETED".equals(task.getStatus())
                || task.getStartedAt() == null
                || task.getCompletedAt() == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "A certificate is available after completing a tracked task.");
        }
        byte[] pdf = certificates.generate(volunteer.getFullName(), task);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"helphub-certificate-task-" + task.getId() + ".pdf\"")
                .body(pdf);
    }

    private void migrateUniqueNamedAssignments(AppUser volunteer) {
        List<AppUser> matches = users.findByFullNameAndRole(volunteer.getFullName(), "VOLUNTEER");
        if (matches.size() == 1 && volunteer.getEmail().equals(matches.get(0).getEmail())) {
            for (VolunteerTask task : tasks.findByVolunteerNameAndVolunteerEmailIsNull(volunteer.getFullName())) {
                task.setVolunteerEmail(volunteer.getEmail());
                if ("AVAILABLE".equals(task.getStatus())) {
                    task.setStatus("ASSIGNED");
                }
                tasks.save(task);
            }
        }
    }

    private VolunteerTask task(Long id) {
        return tasks.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private VolunteerTask updateableTask(Long id) {
        return tasks.findLockedById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private AppUser requireVolunteer(Principal principal) {
        AppUser actor = user(principal);
        if (!"VOLUNTEER".equals(actor.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return actor;
    }

    private AppUser user(Principal principal) {
        return users.findByEmail(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    private void notifyNgoTaskUpdate(VolunteerTask task, String message) {
        if (task.getAssignedNgoEmail() == null) {
            ngoNotifications.notifyAllNgos("Volunteer task update", message);
        } else {
            ngoNotifications.notifyNgo(
                    task.getAssignedNgoEmail(), "Volunteer task update", message);
        }
    }
}
