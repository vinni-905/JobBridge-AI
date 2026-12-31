
package com.jobbridge.backend.controller;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.jobbridge.backend.entity.Job;
import com.jobbridge.backend.repository.JobRepository;

@RestController
@RequestMapping("/api/jobs")
@CrossOrigin(origins = "http://localhost:3000")
public class JobController {

    private final JobRepository jobRepository;

    public JobController(JobRepository jobRepository) {
        this.jobRepository = jobRepository;
    }

    @GetMapping
    public List<Job> getAllJobs() {
        return jobRepository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Job> getJobById(@PathVariable Long id) {
        Optional<Job> job = jobRepository.findById(id);

        return job.map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<?> createJob(@RequestBody Job job) {

        if (job.getTitle() == null || job.getTitle().isBlank()
                || job.getCompanyName() == null || job.getCompanyName().isBlank()
                || job.getSourceUrl() == null || job.getSourceUrl().isBlank()) {
            return ResponseEntity.badRequest()
                    .body("Title, company and source URL are required.");
        }

        String sourceUrl = job.getSourceUrl().trim();
        String title = job.getTitle().trim();
        String company = job.getCompanyName().trim();
        String location = job.getLocation();

        if (jobRepository.existsBySourceUrlIgnoreCase(sourceUrl)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("This job listing already exists.");
        }

        if (location != null && !location.isBlank()) {
            Optional<Job> existingJob =
                    jobRepository.findByTitleIgnoreCaseAndCompanyNameIgnoreCaseAndLocationIgnoreCase(
                            title, company, location.trim());

            if (existingJob.isPresent()) {
                return ResponseEntity.status(HttpStatus.CONFLICT)
                        .body("A similar job listing already exists.");
            }
        }

        job.setId(null);
        job.setTitle(title);
        job.setCompanyName(company);
        job.setSourceUrl(sourceUrl);

        if (job.getStatus() == null || job.getStatus().isBlank()) {
            job.setStatus("UNVERIFIED");
        }

        Job savedJob = jobRepository.save(job);

        return ResponseEntity.status(HttpStatus.CREATED).body(savedJob);
    }

    @PutMapping("/{id}/verify")
    public ResponseEntity<?> verifyJob(
            @PathVariable Long id,
            @RequestBody Map<String, String> request) {

        Optional<Job> optionalJob = jobRepository.findById(id);

        if (optionalJob.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        String status = request.get("status");

        if (status == null ||
                !List.of("VERIFIED", "EXPIRED", "REJECTED").contains(status)) {
            return ResponseEntity.badRequest()
                    .body("Status must be VERIFIED, EXPIRED or REJECTED.");
        }

        Job job = optionalJob.get();

        job.setStatus(status);
        job.setLastVerifiedAt(LocalDateTime.now());

        Job updatedJob = jobRepository.save(job);

        return ResponseEntity.ok(updatedJob);
    }
}
