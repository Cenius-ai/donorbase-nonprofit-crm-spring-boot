package org.donorbase.web;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Validator;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVRecord;
import org.donorbase.service.DonorService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.WebUtils;

import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Controller
@RequestMapping("/donors/import")
public class DonorImportController {
    private static final String PENDING = DonorImportController.class.getName();
    private static final List<String> HEADER = List.of("name", "email", "phone", "company");
    private final DonorService donors;
    private final Validator validator;

    public DonorImportController(DonorService donors, Validator validator) {
        this.donors = donors;
        this.validator = validator;
    }

    public record Row(long line, DonorForm donor, List<String> errors) {}
    private record Preview(String id, List<DonorForm> donors) {}

    @GetMapping
    public String form(Model model) {
        model.addAttribute("pageTitle", "Import donors");
        return "donors/import";
    }

    @PostMapping
    public String preview(@RequestParam("file") MultipartFile file, HttpSession session, Model model) {
        session.removeAttribute(PENDING);
        List<Row> rows = new ArrayList<>();
        long line = 1;
        try {
            String text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(file.getBytes())).toString();
            try (var parser = CSVFormat.RFC4180.parse(new StringReader(text.startsWith("\uFEFF") ? text.substring(1) : text))) {
                var records = parser.iterator();
                if (!records.hasNext() || !records.next().toList().equals(HEADER)) {
                    model.addAttribute("error", "Line 1 must be name,email,phone,company.");
                    return form(model);
                }
                line = parser.getCurrentLineNumber() + 1;
                while (records.hasNext()) {
                    if (rows.size() == 500) {
                        model.addAttribute("error", "Please upload at most 500 donors at a time.");
                        return form(model);
                    }
                    rows.add(row(line, records.next()));
                    line = parser.getCurrentLineNumber() + 1;
                }
            }
        } catch (IOException | UncheckedIOException ex) {
            model.addAttribute("error", "Line " + line + " could not be read. Check UTF-8 encoding and CSV quotes.");
            return form(model);
        }
        if (rows.isEmpty()) {
            model.addAttribute("error", "Include at least one donor after the header.");
        } else if (rows.stream().allMatch(row -> row.errors().isEmpty())) {
            String id = UUID.randomUUID().toString();
            session.setAttribute(PENDING, new Preview(id, rows.stream().map(Row::donor).toList()));
            model.addAttribute("previewId", id);
        }
        model.addAttribute("rows", rows);
        return form(model);
    }

    private Row row(long line, CSVRecord record) {
        DonorForm donor = new DonorForm();
        if (record.size() != HEADER.size()) {
            return new Row(line, donor, List.of("Expected four columns."));
        }
        String[] name = record.get(0).strip().split("\\s+", 2);
        donor.setFirstName(name[0]);
        donor.setLastName(name.length > 1 ? name[1] : "");
        donor.setEmail(record.get(1).strip());
        donor.setPhone(record.get(2).strip());
        String company = record.get(3).strip();
        if (!company.isEmpty()) {
            donor.setNotes("Company: " + company);
        }
        return new Row(line, donor, validator.validate(donor).stream()
                .map(violation -> violation.getMessage()).sorted().toList());
    }

    @PostMapping("/confirm")
    public String confirm(@RequestParam("previewId") String id, HttpSession session) {
        Preview preview;
        synchronized (WebUtils.getSessionMutex(session)) {
            preview = (Preview) session.getAttribute(PENDING);
            if (preview == null || !preview.id().equals(id)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Preview expired. Please upload the file again.");
            }
            session.removeAttribute(PENDING);
        }
        donors.importDonors(preview.donors());
        return "redirect:/donors";
    }
}
