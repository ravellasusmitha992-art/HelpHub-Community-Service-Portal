package com.helphub.controller;

import com.helphub.model.AppUser;
import com.helphub.dto.HelpRequestUpdate;
import com.helphub.model.HelpRequest;
import com.helphub.repository.AppUserRepository;
import com.helphub.repository.HelpRequestRepository;
import com.helphub.service.NgoNotificationService;
import com.helphub.validation.HelpRequestInput;
import com.helphub.validation.HelpRequestWorkflow;
import com.helphub.validation.InputRules;
import com.helphub.validation.RequestPriority;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/requests")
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
            if ("ADMIN".equals(actor.getRole())) return requests.findAll();
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This role cannot view help request records.");
        }
        List<HelpRequest> visible = new ArrayList<>(
                requests.findByStatusAndManagedByNgoEmailIsNull("PENDING"));
        visible.addAll(requests.findByStatusAndManagedByNgoEmailIsNull("APPROVED"));
        visible.addAll(requests.findByManagedByNgoEmail(actor.getEmail()));
        return visible;
    }

    @PostMapping
    @Transactional
    public HelpRequest add(@RequestBody HelpRequest request, Principal principal) {
        AppUser actor = user(principal);
        if (!"USER".equals(actor.getRole())) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only community members can raise help requests.");
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request details are required.");
        }
        final HelpRequestInput input;
        final String requesterName;
        final String priority;
        try {
            input = HelpRequestInput.from(request.getCategory(), request.getDescription(), request.getLocation());
            priority = RequestPriority.normalize(request.getPriority());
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
        created.setPriority(priority);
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

    @PatchMapping("/{id}/details")
    @Transactional
    public HelpRequest update(@PathVariable Long id,@RequestBody HelpRequestUpdate details,Principal principal) {
        AppUser actor=user(principal);
        if(!"USER".equals(actor.getRole()))throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        HelpRequest request=requests.findLockedById(id)
                .filter(item->actor.getEmail().equals(item.getRequesterEmail()))
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
        if(!HelpRequestWorkflow.requesterCanCancel(request.getStatus(),request.getManagedByNgoEmail(),request.getAssignedVolunteerEmail())){
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Only unassigned pending requests can be edited.");
        }
        if(details==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Request details are required.");
        final HelpRequestUpdate input;
        try{input=details.validated();}catch(IllegalArgumentException invalid){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,invalid.getMessage());}
        request.setCategory(input.category());request.setDescription(input.description());
        request.setLocation(input.location());request.setPriority(input.priority());
        return requests.save(request);
    }

    @PatchMapping("/{id}/cancel")
    @Transactional
    public HelpRequest cancel(@PathVariable Long id, Principal principal) {
        AppUser actor = user(principal);
        if (!"USER".equals(actor.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        HelpRequest request = requests.findLockedById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!actor.getEmail().equals(request.getRequesterEmail())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        if (!HelpRequestWorkflow.requesterCanCancel(request.getStatus(),
                request.getManagedByNgoEmail(), request.getAssignedVolunteerEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only unassigned pending requests can be cancelled.");
        }
        request.setStatus("CANCELLED");
        return requests.save(request);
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
        if (!HelpRequestWorkflow.supported(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown help request status.");
        }
        HelpRequest request = requests.findLockedById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if ("CANCELLED".equals(request.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cancelled requests cannot be reopened.");
        }
        if (!HelpRequestWorkflow.ngoTransition(request.getStatus(), status)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Invalid help request status transition.");
        }
        if ("NGO".equals(actor.getRole())) {
            if (request.getManagedByNgoEmail() != null
                    && !actor.getEmail().equals(request.getManagedByNgoEmail())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            }
            request.setManagedByNgoEmail(actor.getEmail());
        }
        request.setStatus(status);
        return requests.save(request);
    }

    private AppUser user(Principal principal) {
        return users.findByEmail(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
