package com.jobbridge.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.jobbridge.backend.entity.Job;
import com.jobbridge.backend.entity.SavedJob;
import com.jobbridge.backend.entity.User;
import com.jobbridge.backend.entity.UserRole;
import com.jobbridge.backend.repository.JobRepository;
import com.jobbridge.backend.repository.SavedJobRepository;
import com.jobbridge.backend.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class SavedJobControllerTests {

    private static final Long USER_ID = 42L;

    @Mock
    private SavedJobRepository savedJobRepository;

    @Mock
    private JobRepository jobRepository;

    @Mock
    private UserRepository userRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        SavedJobController controller = new SavedJobController(
                savedJobRepository,
                jobRepository,
                userRepository
        );

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .build();
    }

    private User createSampleUser() {
        User user = new User();
        user.setId(USER_ID);
        user.setEmail("user@example.com");
        user.setRole(UserRole.USER);
        return user;
    }

    private Job createSampleJob() {
        Job job = new Job();
        job.setId(7L);
        job.setTitle("Junior Java Developer");
        job.setCompanyName("GitLab");
        job.setLocation("Bangalore, India");
        job.setSourceUrl(
                "https://job-boards.greenhouse.io/gitlab/jobs/123456"
        );
        job.setStatus("UNVERIFIED");
        return job;
    }

    private SavedJob createSampleSavedJob() {
        SavedJob savedJob = new SavedJob();
        savedJob.setId(11L);
        savedJob.setJob(createSampleJob());
        savedJob.setUser(createSampleUser());
        return savedJob;
    }

    @Test
    void shouldReturnOnlyCurrentUsersSavedJobs() throws Exception {

        when(savedJobRepository.findAllByUser_Id(USER_ID))
                .thenReturn(List.of(createSampleSavedJob()));

        mockMvc.perform(get("/api/saved-jobs")
                .principal(() -> USER_ID.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(11))
                .andExpect(jsonPath("$[0].job.id").value(7))
                .andExpect(jsonPath("$[0].job.title")
                        .value("Junior Java Developer"))
                .andExpect(jsonPath("$[0].job.companyName")
                        .value("GitLab"));

        verify(savedJobRepository).findAllByUser_Id(USER_ID);
    }

    @Test
    void shouldSaveJobForCurrentUser() throws Exception {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(createSampleUser()));

        when(savedJobRepository.existsByUser_IdAndJob_Id(USER_ID, 7L))
                .thenReturn(false);

        when(jobRepository.findById(7L))
                .thenReturn(Optional.of(createSampleJob()));

        when(savedJobRepository.save(any(SavedJob.class)))
                .thenAnswer(invocation -> {
                    SavedJob savedJob = invocation.getArgument(0);
                    savedJob.setId(11L);
                    return savedJob;
                });

        mockMvc.perform(post("/api/saved-jobs/7")
                .principal(() -> USER_ID.toString()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(11))
                .andExpect(jsonPath("$.job.id").value(7))
                .andExpect(jsonPath("$.job.title")
                        .value("Junior Java Developer"));

        verify(savedJobRepository).save(any(SavedJob.class));
    }

    @Test
    void shouldRejectJobAlreadySavedByCurrentUser() throws Exception {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(createSampleUser()));

        when(savedJobRepository.existsByUser_IdAndJob_Id(USER_ID, 7L))
                .thenReturn(true);

        mockMvc.perform(post("/api/saved-jobs/7")
                .principal(() -> USER_ID.toString()))
                .andExpect(status().isConflict());

        verify(jobRepository, never()).findById(7L);
        verify(savedJobRepository, never()).save(any(SavedJob.class));
    }

    @Test
    void shouldReturnNotFoundWhenSavingMissingJob() throws Exception {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(createSampleUser()));

        when(savedJobRepository.existsByUser_IdAndJob_Id(USER_ID, 999L))
                .thenReturn(false);

        when(jobRepository.findById(999L))
                .thenReturn(Optional.empty());

        mockMvc.perform(post("/api/saved-jobs/999")
                .principal(() -> USER_ID.toString()))
                .andExpect(status().isNotFound());

        verify(savedJobRepository, never()).save(any(SavedJob.class));
    }

    @Test
    void shouldRemoveCurrentUsersSavedJob() throws Exception {

        when(savedJobRepository.existsByUser_IdAndJob_Id(USER_ID, 7L))
                .thenReturn(true);

        mockMvc.perform(delete("/api/saved-jobs/7")
                .principal(() -> USER_ID.toString()))
                .andExpect(status().isNoContent());

        verify(savedJobRepository)
                .deleteByUser_IdAndJob_Id(USER_ID, 7L);
    }

    @Test
    void shouldNotRemoveAnotherUsersSavedJob() throws Exception {

        when(savedJobRepository.existsByUser_IdAndJob_Id(USER_ID, 7L))
                .thenReturn(false);

        mockMvc.perform(delete("/api/saved-jobs/7")
                .principal(() -> USER_ID.toString()))
                .andExpect(status().isNotFound());

        verify(savedJobRepository, never())
                .deleteByUser_IdAndJob_Id(any(), any());
    }
}