package com.helphub.controller;

import com.helphub.dto.HelpRequestUpdate;
import com.helphub.model.*;
import com.helphub.repository.*;
import com.helphub.service.NgoNotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class HelpRequestEditTest {
    private final HelpRequestRepository requests=mock(HelpRequestRepository.class);
    private final AppUserRepository users=mock(AppUserRepository.class);
    private final HelpRequestController controller=new HelpRequestController(requests,users,mock(NgoNotificationService.class));
    private final HelpRequestUpdate input=new HelpRequestUpdate("Food"," Meal delivery "," Guntur ","high");
    private HelpRequest request(){
        AppUser u=new AppUser();u.setEmail("user@example.test");u.setRole("USER");
        when(users.findByEmail(u.getEmail())).thenReturn(Optional.of(u));
        HelpRequest r=new HelpRequest();r.setRequesterEmail(u.getEmail());
        when(requests.findLockedById(1L)).thenReturn(Optional.of(r));return r;
    }
    @Test void updateKeepsOwnershipAndNormalizesDetails(){
        HelpRequest r=request();when(requests.save(r)).thenReturn(r);
        var result=controller.update(1L,input,()->"user@example.test");
        assertEquals("Meal delivery",result.getDescription());assertEquals("HIGH",result.getPriority());
        assertEquals("PENDING",result.getStatus());assertEquals("user@example.test",result.getRequesterEmail());
    }
    @Test void invalidAndAssignedRequestsCannotBeChanged(){
        HelpRequest r=request();
        assertEquals(400,assertThrows(ResponseStatusException.class,()->controller.update(1L,new HelpRequestUpdate("","x","y","HIGH"),()->"user@example.test")).getStatusCode().value());
        r.setManagedByNgoEmail("ngo@example.test");
        assertEquals(409,assertThrows(ResponseStatusException.class,()->controller.update(1L,input,()->"user@example.test")).getStatusCode().value());
        r.setRequesterEmail("other@example.test");
        assertEquals(404,assertThrows(ResponseStatusException.class,()->controller.update(1L,input,()->"user@example.test")).getStatusCode().value());
        verify(requests,never()).save(any());
    }
}
