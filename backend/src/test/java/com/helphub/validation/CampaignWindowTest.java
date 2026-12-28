package com.helphub.validation;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CampaignWindowTest {
    @Test void openWindowIncludesBothBoundaryDays() {
        LocalDate start=LocalDate.of(2026,12,1),end=start.plusDays(2);
        assertTrue(CampaignWindow.isOpen("UPCOMING",start,end,start));
        assertTrue(CampaignWindow.isOpen("ACTIVE",start,end,end));
        assertFalse(CampaignWindow.isOpen("ACTIVE",start,end,end.plusDays(1)));
        assertFalse(CampaignWindow.isOpen("COMPLETED",start,end,start));
    }
    @Test void derivesInitialStateFromDates() {
        LocalDate today=LocalDate.of(2026,12,1);
        assertEquals("UPCOMING",CampaignWindow.initialStatus(today.plusDays(1),today.plusDays(2),today));
        assertEquals("ACTIVE",CampaignWindow.initialStatus(today,today,today));
        assertEquals("COMPLETED",CampaignWindow.initialStatus(today.minusDays(3),today.minusDays(1),today));
    }
}
