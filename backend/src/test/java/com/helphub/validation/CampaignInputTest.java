package com.helphub.validation;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CampaignInputTest {
    @Test void trimsValuesAndAcceptsSameDayCampaign() {
        LocalDate date=LocalDate.of(2026,12,1);
        var campaign=CampaignInput.from(" Drive "," Details "," Guntur ",date,date);
        assertEquals("Drive",campaign.title());assertEquals(date,campaign.endDate());
    }
    @Test void rejectsReversedDatesAndFieldOverflow() {
        LocalDate date=LocalDate.of(2026,12,1);
        assertThrows(IllegalArgumentException.class,()->CampaignInput.from("Drive","Details","Guntur",date,date.minusDays(1)));
        assertThrows(IllegalArgumentException.class,()->CampaignInput.from("X".repeat(151),"Details","Guntur",date,date));
    }
}
