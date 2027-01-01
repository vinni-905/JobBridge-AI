package com.jobbridge.backend.controller;

import com.jobbridge.backend.entity.Job;
import com.jobbridge.backend.entity.SavedJob;
import com.jobbridge.backend.entity.User;
import com.jobbridge.backend.repository.JobRepository;
import com.jobbridge.backend.repository.SavedJobRepository;
import com.jobbridge.backend.repository.UserRepository;

import java.security.Principal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/saved-jobs")
public class SavedJobController {

    private final SavedJobRepository savedJobRepository;
    private final JobRepository jobRepository;
    private final UserRepository userRepository;

    public SavedJobController(
            SavedJobRepository savedJobRepository,
            JobRepository jobRepository,
            UserRepository userRepository) {

        this.savedJobRepository = savedJobRepository;
        this.jobRepository = jobRepository;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<List<SavedJob>> getSavedJobs(
            Principal principal) {

        Long userId = getUserId(principal);

        return ResponseEntity.ok(
                savedJobRepository.findAllByUser_Id(userId)
        );
    }

    @PostMapping("/{jobId}")
    public ResponseEntity<SavedJob> saveJob(
            @PathVariable Long jobId,
            Principal principal) {

        Long userId = getUserId(principal);

        User user = userRepository.findById(userId).orElse(null);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if (savedJobRepository.existsByUser_IdAndJob_Id(userId, jobId)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }

        Job job = jobRepository.findById(jobId).orElse(null);

        if (job == null) {
            return ResponseEntity.notFound().build();
        }

        SavedJob savedJob = new SavedJob();
        savedJob.setJob(job);
        savedJob.setUser(user);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(savedJobRepository.save(savedJob));
    }

    @DeleteMapping("/{jobId}")
    public ResponseEntity<Void> removeSavedJob(
            @PathVariable Long jobId,
            Principal principal) {

        Long userId = getUserId(principal);

        if (!savedJobRepository.existsByUser_IdAndJob_Id(userId, jobId)) {
            return ResponseEntity.notFound().build();
        }

        savedJobRepository.deleteByUser_IdAndJob_Id(userId, jobId);

        return ResponseEntity.noContent().build();
    }

    private Long getUserId(Principal principal) {
        return Long.parseLong(principal.getName());
    }
}