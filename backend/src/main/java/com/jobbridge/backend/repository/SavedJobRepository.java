package com.jobbridge.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import com.jobbridge.backend.entity.SavedJob;

public interface SavedJobRepository extends JpaRepository<SavedJob, Long> {

    // User-scoped operations
    List<SavedJob> findAllByUser_Id(Long userId);

    Optional<SavedJob> findByUser_IdAndJob_Id(Long userId, Long jobId);

    boolean existsByUser_IdAndJob_Id(Long userId, Long jobId);

    @Transactional
    void deleteByUser_IdAndJob_Id(Long userId, Long jobId);

    // Temporary compatibility methods for the existing controller.
    // These will be removed during the controller security update.
    Optional<SavedJob> findByJobId(Long jobId);

    boolean existsByJobId(Long jobId);

    @Transactional
    void deleteByJobId(Long jobId);
}