package com.vulnfollowup.backend.controller;

import com.vulnfollowup.backend.dto.ReportJobResponse;
import com.vulnfollowup.backend.service.ReportService;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/api")
public class ReportController {

    private final ReportService reports;

    public ReportController(ReportService reports) {
        this.reports = reports;
    }

    @PostMapping("/reports")
    public ResponseEntity<ReportJobResponse> create(Authentication user) {
        ReportJobResponse job = reports.submit(user.getName());
        return ResponseEntity.accepted().location(URI.create("/api/jobs/" + job.id())).body(job);
    }

    @GetMapping("/jobs/{id}")
    public ReportJobResponse status(@PathVariable long id, Authentication user) {
        return reports.status(id, user.getName());
    }

    @GetMapping("/reports/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable long id, Authentication user) {
        Resource csv = reports.download(id, user.getName());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("pendientes-" + id + ".csv").build().toString())
                .body(csv);
    }
}
