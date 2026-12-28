package com.helphub.service;

import com.helphub.model.VolunteerTask;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertTrue;

class VolunteerCertificateGeneratorTest {

    @Test
    void certificateContainsVolunteerTaskAndMeasuredServiceDetails() {
        VolunteerTask task = new VolunteerTask();
        task.setTitle("Community garden");
        task.setDescription("Prepare the planting beds");
        task.setLocation("North Community Center");
        task.setStartedAt(Instant.parse("2026-01-01T10:00:00Z"));
        task.setCompletedAt(Instant.parse("2026-01-01T12:00:00Z"));

        byte[] report = new VolunteerCertificateGenerator()
                .generate("Avery Volunteer", task);
        String pdf = new String(report, StandardCharsets.ISO_8859_1);

        assertTrue(pdf.startsWith("%PDF-1.4"));
        assertTrue(pdf.contains("Avery Volunteer"));
        assertTrue(pdf.contains("Community garden"));
        assertTrue(pdf.contains("Prepare the planting beds"));
        assertTrue(pdf.contains("North Community Center"));
        assertTrue(pdf.contains("Completion date:"));
        assertTrue(pdf.contains("Service hours: 2.00"));
    }
}
