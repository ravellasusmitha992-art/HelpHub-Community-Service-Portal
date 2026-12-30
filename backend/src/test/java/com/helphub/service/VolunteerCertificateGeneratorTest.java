package com.helphub.service;

import com.helphub.model.VolunteerTask;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class VolunteerCertificateGeneratorTest {

    private final VolunteerCertificateGenerator generator =
            new VolunteerCertificateGenerator();

    @Test
    void certificateContainsVolunteerTaskAndMeasuredServiceDetails() {
        VolunteerTask task = task();
        byte[] report = generator.generate("Avery Volunteer", task);
        String pdf = new String(report, StandardCharsets.ISO_8859_1);

        assertTrue(pdf.startsWith("%PDF-1.4"));
        assertTrue(pdf.contains("Avery Volunteer"));
        assertTrue(pdf.contains("Community garden"));
        assertTrue(pdf.contains("Prepare the planting beds"));
        assertTrue(pdf.contains("North Community Center"));
        assertTrue(pdf.contains("Completion date:"));
        assertTrue(pdf.contains("Service hours: 2.00"));
        assertTrue(pdf.endsWith("%%EOF\n"));
    }

    @Test
    void nullVolunteerNameAndOptionalTaskDetailsAreHandledSafely() {
        VolunteerTask task = task();
        task.setDescription(null);
        task.setLocation(null);

        String pdf = new String(generator.generate(null, task),
                StandardCharsets.ISO_8859_1);

        assertTrue(pdf.startsWith("%PDF-1.4"));
        assertTrue(pdf.contains("Description: "));
        assertTrue(pdf.contains("Location: "));
        assertTrue(pdf.contains("Community garden"));
    }

    @Test
    void specialPdfCharactersAreEscaped() {
        VolunteerTask task = task();
        task.setTitle("Food (Drive) \\ Support");

        String pdf = new String(generator.generate("Avery", task),
                StandardCharsets.ISO_8859_1);

        assertTrue(pdf.contains("Food \\(Drive\\) \\\\ Support"));
    }

    @Test
    void lineBreaksAreReplacedInCertificateText() {
        VolunteerTask task = task();
        task.setDescription("First line\nSecond line");
        task.setLocation("North\rCenter");

        String pdf = new String(generator.generate("Avery\nVolunteer", task),
                StandardCharsets.ISO_8859_1);

        assertTrue(pdf.contains("Avery Volunteer"));
        assertTrue(pdf.contains("First line Second line"));
        assertTrue(pdf.contains("North Center"));
    }

    @Test
    void unsupportedUnicodeCharactersAreReplacedSafely() {
        VolunteerTask task = task();
        task.setTitle("Community garden ??");

        String pdf = new String(generator.generate("Avery", task),
                StandardCharsets.ISO_8859_1);

        assertTrue(pdf.contains("Community garden ?"));
        assertTrue(pdf.startsWith("%PDF-1.4"));
    }

    private VolunteerTask task() {
        VolunteerTask task = new VolunteerTask();
        task.setTitle("Community garden");
        task.setDescription("Prepare the planting beds");
        task.setLocation("North Community Center");
        task.setStartedAt(Instant.parse("2026-01-01T10:00:00Z"));
        task.setCompletedAt(Instant.parse("2026-01-01T12:00:00Z"));
        return task;
    }
}
