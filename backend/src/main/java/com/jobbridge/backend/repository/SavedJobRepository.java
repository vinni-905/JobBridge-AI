package com.jobbridge.backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import com.jobbridge.backend.entity.SavedJob;

public interface SavedJobRepository extends JpaRepository<SavedJob, Long> {

    Optional<SavedJob> findByJobId(Long jobId);

    boolean existsByJobId(Long jobId);

    @Transactional
    void deleteByJobId(Long jobId);
}