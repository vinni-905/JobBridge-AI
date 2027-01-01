package com.jobbridge.backend.controller;

import com.jobbridge.backend.entity.Application;
import com.jobbridge.backend.entity.Job;
import com.jobbridge.backend.entity.User;
import com.jobbridge.backend.repository.ApplicationRepository;
import com.jobbridge.backend.repository.JobRepository;
import com.jobbridge.backend.repository.UserRepository;

import java.security.Principal;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationRepository applicationRepository;
    private final JobRepository jobRepository;
    private final UserRepository userRepository;

    private static final Set<String> VALID_STATUSES = Set.of(
            "APPLIED", "ASSESSMENT", "INTERVIEW", "OFFER", "REJECTED"
    );

    public ApplicationController(
            ApplicationRepository applicationRepository,
            JobRepository jobRepository,
            UserRepository userRepository) {

        this.applicationRepository = applicationRepository;
        this.jobRepository = jobRepository;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<List<Application>> getApplications(
            Principal principal) {

        Long userId = getUserId(principal);

        return ResponseEntity.ok(
                applicationRepository.findAllByUser_Id(userId)
        );
    }

    @PostMapping("/{jobId}")
    public ResponseEntity<Application> trackApplication(
            @PathVariable Long jobId,
            @RequestBody(required = false) Application request,
            Principal principal) {

        Long userId = getUserId(principal);

        User user = userRepository.findById(userId).orElse(null);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if (applicationRepository.existsByUser_IdAndJob_Id(userId, jobId)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }

        Job job = jobRepository.findById(jobId).orElse(null);

        if (job == null) {
            return ResponseEntity.notFound().build();
        }

        Application application = new Application();
        application.setJob(job);
        application.setUser(user);

        if (request != null && request.getNotes() != null) {
            application.setNotes(request.getNotes());
        }

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(applicationRepository.save(application));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Application> updateApplication(
            @PathVariable Long id,
            @RequestBody Application request,
            Principal principal) {

        Long userId = getUserId(principal);

        Application application = applicationRepository
                .findByIdAndUser_Id(id, userId)
                .orElse(null);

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
    public ResponseEntity<Void> deleteApplication(
            @PathVariable Long id,
            Principal principal) {

        Long userId = getUserId(principal);

        if (!applicationRepository.existsByIdAndUser_Id(id, userId)) {
            return ResponseEntity.notFound().build();
        }

        applicationRepository.deleteByIdAndUser_Id(id, userId);

        return ResponseEntity.noContent().build();
    }

    private Long getUserId(Principal principal) {
        return Long.parseLong(principal.getName());
    }
}