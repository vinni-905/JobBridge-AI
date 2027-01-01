
package com.jobbridge.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import com.jobbridge.backend.entity.Job;
import com.jobbridge.backend.repository.JobRepository;

@ExtendWith(MockitoExtension.class)
class GreenhouseJobImportServiceTests {

    private static final String JOB_URL =
            "https://job-boards.greenhouse.io/gitlab/jobs/123456";

    @Mock
    private GreenhouseBoardRegistry boardRegistry;

    @Mock
    private MultiCompanyDiscoveryService discoveryService;

    @Mock
    private JobRepository jobRepository;

    @InjectMocks
    private GreenhouseJobImportService importService;

    private GreenhouseJobDiscoveryService.DiscoveredJob validJob;

    @BeforeEach
    void setUp() {
        validJob = new GreenhouseJobDiscoveryService.DiscoveredJob(
                "Junior Java Developer",
                "GitLab",
                "Bangalore, India",
                JOB_URL,
                JobEligibilityFilter.Eligibility.ELIGIBLE
        );
    }

    private void givenDiscoveredJobs(
            GreenhouseJobDiscoveryService.DiscoveredJob... jobs) {

        when(boardRegistry.getConfiguredBoards()).thenReturn(
                List.of(
                        new GreenhouseBoardRegistry.EmployerBoard(
                                "GitLab",
                                "gitlab",
                                "https://about.gitlab.com/jobs/"
                        )
                )
        );

        org.mockito.Mockito.when(
                        discoveryService.discoverFromCompanies(List.of("gitlab")))
                .thenReturn(
                        new MultiCompanyDiscoveryService.DiscoveryReport(
                                Arrays.asList(jobs),
                                List.of(
                                        new MultiCompanyDiscoveryService.CompanyResult(
                                                "gitlab",
                                                "SUCCESS",
                                                jobs.length,
                                                "Board fetched successfully."
                                        )
                                )
                        )
                );
    }

    @Test
    void shouldImportValidJobSuccessfully() {

        givenDiscoveredJobs(validJob);

        when(jobRepository.existsBySourceUrlIgnoreCase(JOB_URL))
                .thenReturn(false);

        when(jobRepository
                .findByTitleIgnoreCaseAndCompanyNameIgnoreCaseAndLocationIgnoreCase(
                        "Junior Java Developer",
                        "GitLab",
                        "Bangalore, India"
                ))
                .thenReturn(Optional.empty());

        GreenhouseJobImportService.ImportReport report =
                importService.importRegisteredJobs();

        assertEquals(1, report.discovered());
        assertEquals(1, report.imported());
        assertEquals(0, report.duplicatesSkipped());
        assertEquals(0, report.rejected());
        assertEquals(0, report.failed());

        ArgumentCaptor<Job> jobCaptor =
                ArgumentCaptor.forClass(Job.class);

        verify(jobRepository).saveAndFlush(jobCaptor.capture());

        Job importedJob = jobCaptor.getValue();

        assertEquals("Junior Java Developer", importedJob.getTitle());
        assertEquals("GitLab", importedJob.getCompanyName());
        assertEquals("Bangalore, India", importedJob.getLocation());
        assertEquals("Greenhouse", importedJob.getSourceName());
        assertEquals(JOB_URL, importedJob.getSourceUrl());
        assertEquals("ELIGIBLE", importedJob.getExperienceLevel());
        assertEquals("UNVERIFIED", importedJob.getStatus());

        assertEquals(
                List.of("Junior Java Developer - GitLab"),
                report.importedJobs()
        );
    }

    @Test
    public void shouldSkipExistingJobUrl() {

        givenDiscoveredJobs(validJob);

        when(jobRepository.existsBySourceUrlIgnoreCase(JOB_URL))
                .thenReturn(true);

        GreenhouseJobImportService.ImportReport report =
                importService.importRegisteredJobs();

        assertEquals(0, report.imported());
        assertEquals(1, report.duplicatesSkipped());
        assertEquals(0, report.failed());

        verify(jobRepository, never()).saveAndFlush(any(Job.class));
    }

    @Test
    void shouldRejectInvalidGreenhouseUrl() {

        GreenhouseJobDiscoveryService.DiscoveredJob invalidJob =
                new GreenhouseJobDiscoveryService.DiscoveredJob(
                        "Junior Java Developer",
                        "GitLab",
                        "Bangalore, India",
                        "https://example.com/jobs/123",
                        JobEligibilityFilter.Eligibility.ELIGIBLE
                );

        givenDiscoveredJobs(invalidJob);

        GreenhouseJobImportService.ImportReport report =
                importService.importRegisteredJobs();

        assertEquals(1, report.discovered());
        assertEquals(0, report.imported());
        assertEquals(1, report.rejected());
        assertEquals(0, report.failed());

        verifyNoInteractions(jobRepository);
    }

    @Test
    @SuppressWarnings("unused")
    void shouldCountConcurrentDuplicateAsSkipped() {

        givenDiscoveredJobs(validJob);

        // First check: URL does not exist.
        // Second check: another request has inserted it.
        when(jobRepository.existsBySourceUrlIgnoreCase(JOB_URL))
                .thenReturn(false, true);

        when(jobRepository
                .findByTitleIgnoreCaseAndCompanyNameIgnoreCaseAndLocationIgnoreCase(
                        "Junior Java Developer",
                        "GitLab",
                        "Bangalore, India"
                ))
                .thenReturn(Optional.empty());

        when(jobRepository.saveAndFlush(any(Job.class)))
                .thenThrow(
                        new DataIntegrityViolationException(
                                "Duplicate source URL"
                        )
                );

        GreenhouseJobImportService.ImportReport report =
                importService.importRegisteredJobs();

        assertEquals(0, report.imported());
        assertEquals(1, report.duplicatesSkipped());
        assertEquals(0, report.failed());
    }

    @Test
    public void shouldCountUnrelatedDatabaseErrorAsFailed() {

        givenDiscoveredJobs(validJob);

        // The URL remains absent, so this is not a duplicate URL collision.
        when(jobRepository.existsBySourceUrlIgnoreCase(JOB_URL))
                .thenReturn(false, false);

        when(jobRepository
                .findByTitleIgnoreCaseAndCompanyNameIgnoreCaseAndLocationIgnoreCase(
                        "Junior Java Developer",
                        "GitLab",
                        "Bangalore, India"
                ))
                .thenReturn(Optional.empty());

        when(jobRepository.saveAndFlush(any(Job.class)))
                .thenThrow(
                        new DataIntegrityViolationException(
                                "Unrelated database constraint violation"
                        )
                );

        GreenhouseJobImportService.ImportReport report =
                importService.importRegisteredJobs();

        assertEquals(0, report.imported());
        assertEquals(0, report.duplicatesSkipped());
        assertEquals(1, report.failed());

        assertFalse(report.importedJobs().contains(
                "Junior Java Developer - GitLab"
        ));
    }
}
