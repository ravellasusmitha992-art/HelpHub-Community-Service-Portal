package com.helphub.controller;

import com.helphub.model.AppUser;
import com.helphub.model.HelpRequest;
import com.helphub.repository.AppUserRepository;
import com.helphub.repository.HelpRequestRepository;
import com.helphub.service.NgoNotificationService;
import com.helphub.validation.HelpRequestInput;
import com.helphub.validation.InputRules;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/requests")
@CrossOrigin(origins = "http://localhost:5173")
public class HelpRequestController {

    private final HelpRequestRepository requests;
    private final AppUserRepository users;
    private final NgoNotificationService ngoNotifications;

    public HelpRequestController(
            HelpRequestRepository requests,
            AppUserRepository users,
            NgoNotificationService ngoNotifications) {
        this.requests = requests;
        this.users = users;
        this.ngoNotifications = ngoNotifications;
    }

    @GetMapping
    public List<HelpRequest> all(Principal principal) {
        AppUser actor = user(principal);
        if (!"NGO".equals(actor.getRole())) {
            if ("USER".equals(actor.getRole())) {
                return requests.findByRequesterEmail(actor.getEmail());
            }
            return requests.findAll();
        }
        List<HelpRequest> visible = new ArrayList<>(
                requests.findByStatusAndManagedByNgoEmailIsNull("PENDING"));
        visible.addAll(requests.findByManagedByNgoEmail(actor.getEmail()));
        return visible;
    }

    @PostMapping
    @Transactional
    public HelpRequest add(@RequestBody HelpRequest request, Principal principal) {
        AppUser actor = user(principal);
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request details are required.");
        }
        final HelpRequestInput input;
        final String requesterName;
        try {
            input = HelpRequestInput.from(request.getCategory(), request.getDescription(), request.getLocation());
            String supplied = InputRules.clean(request.getRequesterName());
            requesterName = InputRules.required("USER".equals(actor.getRole()) || supplied.isEmpty()
                    ? actor.getFullName() : supplied, "Requester name", 255);
        } catch (IllegalArgumentException invalid) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, invalid.getMessage());
        }
        HelpRequest created = new HelpRequest();
        created.setCategory(input.category());
        created.setDescription(input.description());
        created.setLocation(input.location());
        created.setRequesterName(requesterName);
        if ("USER".equals(actor.getRole())) {
            created.setRequesterEmail(actor.getEmail());
        }
        created.setStatus("PENDING");
        HelpRequest saved = requests.save(created);
        if ("USER".equals(actor.getRole())) {
            ngoNotifications.notifyAllNgos(
                    "New help request",
                    "A new " + saved.getCategory() + " help request is available for review.");
        }
        return saved;
    }

    @PatchMapping("/{id}/status")
    @Transactional
    public HelpRequest status(
            @PathVariable Long id,
            @RequestParam String status,
            Principal principal) {
        AppUser actor = user(principal);
        if (!"NGO".equals(actor.getRole()) && !"ADMIN".equals(actor.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        HelpRequest request = "NGO".equals(actor.getRole())
                ? requests.findLockedById(id)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND))
                : requests.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if ("NGO".equals(actor.getRole())) {
            if (request.getManagedByNgoEmail() != null
                    && !actor.getEmail().equals(request.getManagedByNgoEmail())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            }
            if (!validNgoTransition(request.getStatus(), status)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Invalid help request status transition.");
            }
            request.setManagedByNgoEmail(actor.getEmail());
        }
        request.setStatus(status);
        return requests.save(request);
    }

    private boolean validNgoTransition(String current, String next) {
        return "PENDING".equals(current)
                    && ("APPROVED".equals(next) || "REJECTED".equals(next))
                || "APPROVED".equals(current) && "COMPLETED".equals(next);
    }

    private AppUser user(Principal principal) {
        return users.findByEmail(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
