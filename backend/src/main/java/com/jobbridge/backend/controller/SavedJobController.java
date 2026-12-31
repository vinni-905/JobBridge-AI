package com.jobbridge.backend.controller;

import com.jobbridge.backend.entity.Job;
import com.jobbridge.backend.entity.SavedJob;
import com.jobbridge.backend.repository.JobRepository;
import com.jobbridge.backend.repository.SavedJobRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/saved-jobs")
@CrossOrigin(origins = "http://localhost:3000")
public class SavedJobController {

    private final SavedJobRepository savedJobRepository;
    private final JobRepository jobRepository;

    public SavedJobController(
            SavedJobRepository savedJobRepository,
            JobRepository jobRepository) {
        this.savedJobRepository = savedJobRepository;
        this.jobRepository = jobRepository;
    }

    @GetMapping
    public List<SavedJob> getSavedJobs() {
        return savedJobRepository.findAll();
    }

    @PostMapping("/{jobId}")
    public ResponseEntity<SavedJob> saveJob(@PathVariable Long jobId) {

        if (savedJobRepository.existsByJobId(jobId)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }

        Job job = jobRepository.findById(jobId).orElse(null);

        if (job == null) {
            return ResponseEntity.notFound().build();
        }

        SavedJob savedJob = new SavedJob();
        savedJob.setJob(job);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(savedJobRepository.save(savedJob));
    }

    @DeleteMapping("/{jobId}")
    public ResponseEntity<Void> removeSavedJob(@PathVariable Long jobId) {

        if (!savedJobRepository.existsByJobId(jobId)) {
            return ResponseEntity.notFound().build();
        }

        savedJobRepository.deleteByJobId(jobId);
        return ResponseEntity.noContent().build();
    }
}
