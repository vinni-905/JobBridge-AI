package com.jobbridge.backend.controller;

import com.jobbridge.backend.entity.Application;
import com.jobbridge.backend.entity.Job;
import com.jobbridge.backend.repository.ApplicationRepository;
import com.jobbridge.backend.repository.JobRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/applications")
@CrossOrigin(origins = "http://localhost:3000")
public class ApplicationController {

    private final ApplicationRepository applicationRepository;
    private final JobRepository jobRepository;

    private static final Set<String> VALID_STATUSES = Set.of(
            "APPLIED", "ASSESSMENT", "INTERVIEW", "OFFER", "REJECTED"
    );

    public ApplicationController(
            ApplicationRepository applicationRepository,
            JobRepository jobRepository) {
        this.applicationRepository = applicationRepository;
        this.jobRepository = jobRepository;
    }

    @GetMapping
    public List<Application> getApplications() {
        return applicationRepository.findAll();
    }

    @PostMapping("/{jobId}")
    public ResponseEntity<Application> trackApplication(
            @PathVariable Long jobId,
            @RequestBody(required = false) Application request) {

        if (applicationRepository.existsByJobId(jobId)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }

        Job job = jobRepository.findById(jobId).orElse(null);

        if (job == null) {
            return ResponseEntity.notFound().build();
        }

        Application application = new Application();
        application.setJob(job);

        if (request != null && request.getNotes() != null) {
            application.setNotes(request.getNotes());
        }

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(applicationRepository.save(application));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Application> updateApplication(
            @PathVariable Long id,
            @RequestBody Application request) {

        Application application = applicationRepository.findById(id).orElse(null);

        if (application == null) {
            return ResponseEntity.notFound().build();
        }

        String status = request.getStatus();

        if (status == null || !VALID_STATUSES.contains(status.toUpperCase())) {
            return ResponseEntity.badRequest().build();
        }

        application.setStatus(status.toUpperCase());
        application.setNotes(request.getNotes());

        return ResponseEntity.ok(applicationRepository.save(application));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteApplication(@PathVariable Long id) {

        if (!applicationRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        applicationRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}