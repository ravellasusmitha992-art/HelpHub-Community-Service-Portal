package com.helphub.service;

import com.helphub.model.VolunteerTask;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Service
public class VolunteerCertificateGenerator {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    public byte[] generate(String volunteerName, VolunteerTask task) {
        List<String> lines = List.of(
                "CERTIFICATE OF VOLUNTEER SERVICE",
                "",
                "This certificate is awarded to",
                safe(volunteerName),
                "for completing the volunteer task",
                safe(task.getTitle()),
                "Description: " + safe(task.getDescription()),
                "Location: " + safe(task.getLocation()),
                "Completion date: " + DATE_FORMAT.format(task.getCompletedAt()),
                String.format("Service hours: %.2f", task.getServiceHours()));
        StringBuilder content = new StringBuilder("BT\n/F1 20 Tf\n50 700 Td\n");
        for (int i = 0; i < lines.size(); i++) {
            if (i == 1 || i == 3 || i == 5) {
                content.append("/F1 14 Tf\n");
            } else {
                content.append("/F1 11 Tf\n");
            }
            content.append('(').append(pdfString(lines.get(i))).append(") Tj\n0 -34 Td\n");
        }
        content.append("ET\n");
        return buildPdf(content.toString());
    }

    private byte[] buildPdf(String content) {
        byte[] stream = content.getBytes(StandardCharsets.ISO_8859_1);
        List<String> objects = List.of(
                "<< /Type /Catalog /Pages 2 0 R >>",
                "<< /Type /Pages /Kids [4 0 R] /Count 1 >>",
                "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica "
                        + "/Encoding /WinAnsiEncoding >>",
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] "
                        + "/Resources << /Font << /F1 3 0 R >> >> /Contents 5 0 R >>",
                "<< /Length " + stream.length + " >>\nstream\n"
                        + content + "endstream");
        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        write(pdf, "%PDF-1.4\n");
        List<Integer> offsets = new ArrayList<>();
        for (int i = 0; i < objects.size(); i++) {
            offsets.add(pdf.size());
            write(pdf, (i + 1) + " 0 obj\n" + objects.get(i) + "\nendobj\n");
        }
        int xrefOffset = pdf.size();
        write(pdf, "xref\n0 6\n0000000000 65535 f \n");
        for (int offset : offsets) {
            write(pdf, String.format("%010d 00000 n \n", offset));
        }
        write(pdf, "trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n"
                + xrefOffset + "\n%%EOF\n");
        return pdf.toByteArray();
    }

    private String pdfString(String value) {
        StringBuilder escaped = new StringBuilder();
        for (char character : value.toCharArray()) {
            if (character == '\\' || character == '(' || character == ')') {
                escaped.append('\\');
            }
            escaped.append(character < 32 || character > 255 ? '?' : character);
        }
        return escaped.toString();
    }

    private String safe(String value) {
        return value == null ? "" : value.replace('\n', ' ').replace('\r', ' ');
    }

    private void write(ByteArrayOutputStream output, String text) {
        output.writeBytes(text.getBytes(StandardCharsets.ISO_8859_1));
    }
}
