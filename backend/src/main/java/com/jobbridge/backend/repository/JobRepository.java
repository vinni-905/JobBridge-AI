
package com.jobbridge.backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.jobbridge.backend.entity.Job;

public interface JobRepository extends JpaRepository<Job, Long> {

    boolean existsBySourceUrlIgnoreCase(String sourceUrl);

    Optional<Job> findByTitleIgnoreCaseAndCompanyNameIgnoreCaseAndLocationIgnoreCase(
            String title,
            String companyName,
            String location
    );
}
