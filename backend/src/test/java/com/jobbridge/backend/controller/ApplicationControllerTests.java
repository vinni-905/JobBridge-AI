package com.jobbridge.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.jobbridge.backend.entity.Application;
import com.jobbridge.backend.entity.Job;
import com.jobbridge.backend.entity.User;
import com.jobbridge.backend.entity.UserRole;
import com.jobbridge.backend.repository.ApplicationRepository;
import com.jobbridge.backend.repository.JobRepository;
import com.jobbridge.backend.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class ApplicationControllerTests {

    private static final Long USER_ID = 42L;

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private JobRepository jobRepository;

    @Mock
    private UserRepository userRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ApplicationController controller = new ApplicationController(
                applicationRepository,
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

    private Application createSampleApplication() {
        Application application = new Application();
        application.setId(10L);
        application.setJob(createSampleJob());
        application.setUser(createSampleUser());
        application.setStatus("APPLIED");
        application.setNotes("Initial application");
        return application;
    }

    @Test
    void shouldReturnOnlyCurrentUsersApplications() throws Exception {

        when(applicationRepository.findAllByUser_Id(USER_ID))
                .thenReturn(List.of(createSampleApplication()));

        mockMvc.perform(get("/api/applications")
                .principal(() -> USER_ID.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].status").value("APPLIED"))
                .andExpect(jsonPath("$[0].notes")
                        .value("Initial application"))
                .andExpect(jsonPath("$[0].job.id").value(7));

        verify(applicationRepository).findAllByUser_Id(USER_ID);
    }

    @Test
    void shouldTrackApplicationForCurrentUser() throws Exception {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(createSampleUser()));

        when(applicationRepository
                .existsByUser_IdAndJob_Id(USER_ID, 7L))
                .thenReturn(false);

        when(jobRepository.findById(7L))
                .thenReturn(Optional.of(createSampleJob()));

        when(applicationRepository.save(any(Application.class)))
                .thenAnswer(invocation -> {
                    Application application = invocation.getArgument(0);
                    application.setId(10L);
                    return application;
                });

        String request = """
                {
                    "notes": "Applied through company portal"
                }
                """;

        mockMvc.perform(post("/api/applications/7")
                .principal(() -> USER_ID.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.status").value("APPLIED"))
                .andExpect(jsonPath("$.notes")
                        .value("Applied through company portal"))
                .andExpect(jsonPath("$.job.id").value(7));

        verify(applicationRepository).save(any(Application.class));
    }

    @Test
    void shouldRejectDuplicateApplicationForCurrentUser() throws Exception {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(createSampleUser()));

        when(applicationRepository
                .existsByUser_IdAndJob_Id(USER_ID, 7L))
                .thenReturn(true);

        mockMvc.perform(post("/api/applications/7")
                .principal(() -> USER_ID.toString()))
                .andExpect(status().isConflict());

        verify(jobRepository, never()).findById(7L);
        verify(applicationRepository, never()).save(any(Application.class));
    }

    @Test
    void shouldReturnNotFoundWhenTrackingMissingJob() throws Exception {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(createSampleUser()));

        when(applicationRepository
                .existsByUser_IdAndJob_Id(USER_ID, 999L))
                .thenReturn(false);

        when(jobRepository.findById(999L))
                .thenReturn(Optional.empty());

        mockMvc.perform(post("/api/applications/999")
                .principal(() -> USER_ID.toString()))
                .andExpect(status().isNotFound());

        verify(applicationRepository, never()).save(any(Application.class));
    }

    @Test
    void shouldUpdateCurrentUsersApplication() throws Exception {

        when(applicationRepository.findByIdAndUser_Id(10L, USER_ID))
                .thenReturn(Optional.of(createSampleApplication()));

        when(applicationRepository.save(any(Application.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        String request = """
                {
                    "status": "interview",
                    "notes": "Technical interview scheduled"
                }
                """;

        mockMvc.perform(put("/api/applications/10")
                .principal(() -> USER_ID.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INTERVIEW"))
                .andExpect(jsonPath("$.notes")
                        .value("Technical interview scheduled"))
                .andExpect(jsonPath("$.job.id").value(7));

        verify(applicationRepository).save(any(Application.class));
    }

    @Test
    void shouldRejectInvalidApplicationStatus() throws Exception {

        when(applicationRepository.findByIdAndUser_Id(10L, USER_ID))
                .thenReturn(Optional.of(createSampleApplication()));

        String request = """
                {
                    "status": "PENDING",
                    "notes": "Invalid status test"
                }
                """;

        mockMvc.perform(put("/api/applications/10")
                .principal(() -> USER_ID.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isBadRequest());

        verify(applicationRepository, never()).save(any(Application.class));
    }

    @Test
    void shouldNotUpdateAnotherUsersApplication() throws Exception {

        when(applicationRepository.findByIdAndUser_Id(10L, USER_ID))
                .thenReturn(Optional.empty());

        String request = """
                {
                    "status": "INTERVIEW"
                }
                """;

        mockMvc.perform(put("/api/applications/10")
                .principal(() -> USER_ID.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isNotFound());

        verify(applicationRepository, never()).save(any(Application.class));
    }

    @Test
    void shouldDeleteCurrentUsersApplication() throws Exception {

        when(applicationRepository.existsByIdAndUser_Id(10L, USER_ID))
                .thenReturn(true);

        mockMvc.perform(delete("/api/applications/10")
                .principal(() -> USER_ID.toString()))
                .andExpect(status().isNoContent());

        verify(applicationRepository)
                .deleteByIdAndUser_Id(10L, USER_ID);
    }

    @Test
    void shouldNotDeleteAnotherUsersApplication() throws Exception {

        when(applicationRepository.existsByIdAndUser_Id(10L, USER_ID))
                .thenReturn(false);

        mockMvc.perform(delete("/api/applications/10")
                .principal(() -> USER_ID.toString()))
                .andExpect(status().isNotFound());

        verify(applicationRepository, never())
                .deleteByIdAndUser_Id(any(), any());
    }
}