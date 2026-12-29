package com.helphub.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Runs the real controllers, JWT security, Spring Data repositories and an isolated H2 database.
 * The test does not contact a payment provider or a live database.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:portal_flow;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "helphub.jwt.secret=integration-test-signing-secret-012345678901234567890",
        "helphub.admin.email=admin.integration@example.test",
        "helphub.admin.password=IntegrationTestPass123"
})
@AutoConfigureMockMvc
class PortalWorkflowIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    private JsonNode json(MockHttpServletRequestBuilder request, String token, Object body, int expected) throws Exception {
        if (token != null) request.header("Authorization", "Bearer " + token);
        if (body != null) request.contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(body));
        String content = mvc.perform(request).andExpect(status().is(expected)).andReturn().getResponse().getContentAsString();
        return content.isBlank() ? mapper.getNodeFactory().nullNode() : mapper.readTree(content);
    }

    private String register(String role, String name, String email) throws Exception {
        JsonNode account = json(post("/api/auth/register"), null,
                Map.of("fullName",name,"email",email,"password","IntegrationTestPass123","role",role),200);
        assertEquals(role,account.path("role").asText());
        assertFalse(account.path("token").asText().isBlank());
        return account.path("token").asText();
    }

    @Test void fullRoleWorkflowPersistsAndEnforcesOwnership() throws Exception {
        String suffix=UUID.randomUUID().toString().substring(0,8);
        String userEmail="user."+suffix+"@example.test",volunteerEmail="volunteer."+suffix+"@example.test";
        String member=register("USER","Test member",userEmail);
        String donor=register("DONOR","Test donor","donor."+suffix+"@example.test");
        String volunteer=register("VOLUNTEER","Test volunteer",volunteerEmail);
        String ngo=register("NGO","Test NGO","ngo."+suffix+"@example.test");
        String otherNgo=register("NGO","Other NGO","otherngo."+suffix+"@example.test");
        String admin=json(post("/api/auth/login"),null,Map.of("email","admin.integration@example.test","password","IntegrationTestPass123"),200).path("token").asText();

        json(get("/api/requests"),null,null,401);
        json(get("/api/requests"),donor,null,403);
        json(get("/api/tasks"),member,null,403);
        json(post("/api/auth/register"),null,Map.of("fullName","Invalid","email","invalid."+suffix+"@example.test","password","IntegrationTestPass123","role","ADMIN"),400);
        JsonNode request=json(post("/api/requests"),member,Map.of("category","Food","description","Meal assistance","location","Guntur","priority","HIGH"),200);
        long requestId=request.path("id").asLong();
        assertTrue(requestId>0);
        assertEquals(userEmail,request.path("requesterEmail").asText());
        json(patch("/api/requests/"+requestId+"/details"),member,Map.of("category","Food","description","Meal and water","location","Guntur","priority","HIGH"),200);
        json(patch("/api/requests/"+requestId+"/status").param("status","APPROVED"),admin,null,200);
        JsonNode ngoRequests=json(get("/api/requests"),ngo,null,200);
        assertTrue(ngoRequests.toString().contains("Meal and water"));
        JsonNode assigned=json(post("/api/ngo/requests/"+requestId+"/assign-volunteer"),ngo,Map.of("volunteerEmail",volunteerEmail),200);
        long taskId=assigned.path("id").asLong();
        assertEquals("ASSIGNED",assigned.path("status").asText());
        json(patch("/api/requests/"+requestId+"/status").param("status","COMPLETED"),otherNgo,null,403);
        json(patch("/api/tasks/"+taskId+"/status").param("status","IN_PROGRESS"),volunteer,null,200);
        json(patch("/api/tasks/"+taskId+"/status").param("status","COMPLETED"),volunteer,null,200);
        mvc.perform(get("/api/tasks/"+taskId+"/certificate").header("Authorization","Bearer "+volunteer))
                .andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PDF));
        json(patch("/api/requests/"+requestId+"/status").param("status","COMPLETED"),ngo,null,200);
        assertTrue(json(get("/api/requests"),member,null,200).toString().contains("COMPLETED"));

        JsonNode program=json(post("/api/ngo/programs"),ngo,Map.of("title","Neighborhood cleanup","description","Morning activity","location","Nambur","assignedNgoEmail","untrusted@example.test","status","COMPLETED"),200);
        long programId=program.path("id").asLong();
        assertEquals("AVAILABLE",program.path("status").asText());
        json(post("/api/ngo/tasks/"+programId+"/assign-volunteer"),otherNgo,Map.of("volunteerEmail",volunteerEmail),409);
        json(post("/api/ngo/tasks/"+programId+"/assign-volunteer"),ngo,Map.of("volunteerEmail",volunteerEmail),200);

        JsonNode gift=json(post("/api/donations"),donor,Map.of("donationType","Food","itemOrAmount","Rice bags","anonymous",true),200);
        long giftId=gift.path("id").asLong();
        json(patch("/api/donations/"+giftId+"/status").param("status","APPROVED"),ngo,null,200);
        JsonNode pickup=json(post("/api/donor/donations/"+giftId+"/pickup"),donor,Map.of("address","Community centre","preferredDate",LocalDate.now().plusDays(2).toString(),"preferredTime","10:00"),200);
        long pickupId=pickup.path("id").asLong();
        json(patch("/api/donor/pickups/"+pickupId+"/reschedule"),donor,Map.of("address","New centre","preferredDate",LocalDate.now().plusDays(3).toString(),"preferredTime","11:00"),200);
        assertTrue(json(get("/api/ngo/pickups"),ngo,null,200).toString().contains("New centre"));
        assertFalse(json(get("/api/ngo/pickups"),otherNgo,null,200).toString().contains("New centre"));
        assertEquals("COLLECTED",json(patch("/api/ngo/pickups/"+giftId+"/"+pickupId+"/collect"),ngo,null,200).path("status").asText());
        json(patch("/api/donations/"+giftId+"/status").param("status","COMPLETED"),ngo,null,200);

        JsonNode campaign=json(post("/api/ngo/campaigns"),ngo,Map.of("title","Food drive","description","Local support","location","Guntur","startDate",LocalDate.now().toString(),"endDate",LocalDate.now().plusDays(3).toString()),200);
        long campaignId=campaign.path("id").asLong();
        json(post("/api/donor/campaigns/"+campaignId+"/contributions"),donor,Map.of("amount",25.50,"anonymous",true),200);
        assertTrue(json(get("/api/ngo/campaigns/contributions"),ngo,null,200).toString().contains("25.50") ||
                json(get("/api/ngo/campaigns/contributions"),ngo,null,200).toString().contains("25.5"));

        JsonNode repeat=json(post("/api/donor/recurring"),donor,Map.of("donationType","Books","itemOrAmount","School books","frequency","WEEKLY","startDate",LocalDate.now().plusDays(7).toString(),"anonymous",false),200);
        long scheduleId=repeat.path("id").asLong();
        json(patch("/api/donor/recurring/"+scheduleId+"/status").param("status","PAUSED"),donor,null,200);
        json(patch("/api/donor/recurring/"+scheduleId+"/status").param("status","ACTIVE"),donor,null,200);
        json(patch("/api/ngo/notifications/read-all"),ngo,null,200);
        JsonNode profile=json(patch("/api/account"),member,Map.of("fullName","Updated member"),200);
        assertEquals("Updated member",profile.path("fullName").asText());
        assertFalse(profile.has("password"));
        json(get("/api/health"),null,null,200);
    }
}
