
package com.jobbridge.backend.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.jobbridge.backend.entity.Job;
import com.jobbridge.backend.repository.JobRepository;

@ExtendWith(MockitoExtension.class)
class JobControllerTests {

    @Mock
    private JobRepository jobRepository;

    private MockMvc mockMvc;

    private static final String JOB_URL =
            "https://job-boards.greenhouse.io/gitlab/jobs/123456";

    @BeforeEach
    void setUp() {
        JobController controller = new JobController(jobRepository);

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .build();
    }

    private Job createSampleJob() {

        Job job = new Job();

        job.setId(1L);
        job.setTitle("Junior Java Developer");
        job.setCompanyName("GitLab");
        job.setLocation("Bangalore, India");
        job.setSourceUrl(JOB_URL);
        job.setSourceName("Greenhouse");
        job.setStatus("UNVERIFIED");

        return job;
    }

    @Test
    void shouldReturnAllJobs() throws Exception {

        when(jobRepository.findAll())
                .thenReturn(List.of(createSampleJob()));

        mockMvc.perform(get("/api/jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].title")
                        .value("Junior Java Developer"))
                .andExpect(jsonPath("$[0].companyName")
                        .value("GitLab"));
    }

    @Test
    void shouldReturnJobById() throws Exception {

        when(jobRepository.findById(1L))
                .thenReturn(Optional.of(createSampleJob()));

        mockMvc.perform(get("/api/jobs/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.companyName").value("GitLab"));
    }

    @Test
    void shouldReturnNotFoundForMissingJob() throws Exception {

        when(jobRepository.findById(999L))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/api/jobs/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectJobWithMissingRequiredFields() throws Exception {

        String request = """
                {
                    "companyName": "GitLab",
                    "sourceUrl": "%s"
                }
                """.formatted(JOB_URL);

        mockMvc.perform(post("/api/jobs")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isBadRequest());

        verify(jobRepository, never()).save(any(Job.class));
    }

    @Test
    void shouldRejectDuplicateJobUrl() throws Exception {

        when(jobRepository.existsBySourceUrlIgnoreCase(JOB_URL))
                .thenReturn(true);

        String request = """
                {
                    "title": "Junior Java Developer",
                    "companyName": "GitLab",
                    "location": "Bangalore, India",
                    "sourceUrl": "%s"
                }
                """.formatted(JOB_URL);

        mockMvc.perform(post("/api/jobs")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isConflict());

        verify(jobRepository, never()).save(any(Job.class));
    }

    @Test
    void shouldCreateJobSuccessfully() throws Exception {

        when(jobRepository.existsBySourceUrlIgnoreCase(JOB_URL))
                .thenReturn(false);

        when(jobRepository
                .findByTitleIgnoreCaseAndCompanyNameIgnoreCaseAndLocationIgnoreCase(
                        "Junior Java Developer",
                        "GitLab",
                        "Bangalore, India"))
                .thenReturn(Optional.empty());

        when(jobRepository.save(any(Job.class)))
                .thenAnswer(invocation -> {
                    Job job = invocation.getArgument(0);
                    job.setId(42L);
                    return job;
                });

        String request = """
                {
                    "id": 999,
                    "title": " Junior Java Developer ",
                    "companyName": " GitLab ",
                    "location": "Bangalore, India",
                    "sourceUrl": " %s ",
                    "status": " "
                }
                """.formatted(JOB_URL);

        mockMvc.perform(post("/api/jobs")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.title")
                        .value("Junior Java Developer"))
                .andExpect(jsonPath("$.companyName").value("GitLab"))
                .andExpect(jsonPath("$.status").value("UNVERIFIED"));

        ArgumentCaptor<Job> jobCaptor =
                ArgumentCaptor.forClass(Job.class);

        verify(jobRepository).save(jobCaptor.capture());

        Job savedJob = jobCaptor.getValue();

        assertEquals("Junior Java Developer", savedJob.getTitle());
        assertEquals("GitLab", savedJob.getCompanyName());
        assertEquals(JOB_URL, savedJob.getSourceUrl());
        assertEquals("UNVERIFIED", savedJob.getStatus());
    }

    @Test
    void shouldRejectInvalidVerificationStatus() throws Exception {

        when(jobRepository.findById(1L))
                .thenReturn(Optional.of(createSampleJob()));

        String request = """
                {
                    "status": "PENDING"
                }
                """;

        mockMvc.perform(put("/api/jobs/1/verify")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isBadRequest());

        verify(jobRepository, never()).save(any(Job.class));
    }
}
