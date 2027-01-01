package com.jobbridge.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import com.jobbridge.backend.entity.Application;

public interface ApplicationRepository
        extends JpaRepository<Application, Long> {

    // User-scoped operations
    List<Application> findAllByUser_Id(Long userId);

    boolean existsByUser_IdAndJob_Id(Long userId, Long jobId);

    Optional<Application> findByIdAndUser_Id(Long id, Long userId);

    boolean existsByIdAndUser_Id(Long id, Long userId);

    @Transactional
    void deleteByIdAndUser_Id(Long id, Long userId);

    // Temporary compatibility methods for the existing controller.
    // These will be removed during the controller security update.
    Optional<Application> findByJobId(Long jobId);

    boolean existsByJobId(Long jobId);
}