package com.jobbridge.backend.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.jobbridge.backend.service.GreenhouseBoardRegistry;
import com.jobbridge.backend.service.GreenhouseJobDiscoveryService;
import com.jobbridge.backend.service.GreenhouseJobFetcher;
import com.jobbridge.backend.service.GreenhouseJobImportService;
import com.jobbridge.backend.service.MultiCompanyDiscoveryService;

@ExtendWith(MockitoExtension.class)
class GreenhouseDiscoveryControllerTests {

    @Mock
    private GreenhouseJobFetcher fetcher;

    @Mock
    private GreenhouseBoardRegistry boardRegistry;

    @Mock
    private GreenhouseJobDiscoveryService discoveryService;

    @Mock
    private MultiCompanyDiscoveryService multiCompanyService;

    @Mock
    private GreenhouseJobImportService importService;

    private MockMvc buildMvc(Object controller) {
        return MockMvcBuilders
                .standaloneSetup(controller)
                .build();
    }

    private GreenhouseJobDiscoveryService.DiscoveredJob sampleJob() {
        return new GreenhouseJobDiscoveryService.DiscoveredJob(
                "Junior Java Developer",
                "GitLab",
                "Bangalore, India",
                "https://job-boards.greenhouse.io/gitlab/jobs/123456",
                com.jobbridge.backend.service.JobEligibilityFilter.Eligibility.ELIGIBLE
        );
    }

    private GreenhouseBoardRegistry.EmployerBoard gitLabBoard() {
        return new GreenhouseBoardRegistry.EmployerBoard(
                "GitLab",
                "gitlab",
                "https://about.gitlab.com/jobs/"
        );
    }

    private MultiCompanyDiscoveryService.CompanyResult sampleCompanyResult() {
        return new MultiCompanyDiscoveryService.CompanyResult(
                "gitlab",
                "SUCCESS",
                1,
                "Board fetched successfully."
        );
    }

    @Test
    void shouldFetchRawGreenhouseJobs() throws Exception {

        String response = "{\"jobs\":[]}";

        when(fetcher.fetchJobs("gitlab"))
                .thenReturn(response);

        buildMvc(new DiscoveryController(fetcher))
                .perform(get("/api/discovery/greenhouse/raw/gitlab"))
                .andExpect(status().isOk())
                .andExpect(content().string(response));

        verify(fetcher).fetchJobs("gitlab");
    }

    @Test
    void shouldReturnRegisteredEmployerBoards() throws Exception {

        when(boardRegistry.getConfiguredBoards())
                .thenReturn(List.of(gitLabBoard()));

        buildMvc(new GreenhouseBoardRegistryController(boardRegistry))
                .perform(get("/api/discovery/greenhouse/boards"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].companyName").value("GitLab"))
                .andExpect(jsonPath("$[0].boardToken").value("gitlab"))
                .andExpect(jsonPath("$[0].careersUrl")
                        .value("https://about.gitlab.com/jobs/"));

        verify(boardRegistry).getConfiguredBoards();
    }

    @Test
    void shouldDiscoverSuitableJobs() throws Exception {

        when(discoveryService.discoverJobs("gitlab"))
                .thenReturn(List.of(sampleJob()));

        buildMvc(new GreenhouseDiscoveryController(discoveryService))
                .perform(get("/api/discovery/greenhouse/gitlab/suitable"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title")
                        .value("Junior Java Developer"))
                .andExpect(jsonPath("$[0].company")
                        .value("GitLab"))
                .andExpect(jsonPath("$[0].experienceEligibility")
                        .value("ELIGIBLE"));

        verify(discoveryService).discoverJobs("gitlab");
    }

    @Test
    void shouldDiscoverJobsFromMultipleCompanies() throws Exception {

        MultiCompanyDiscoveryService.DiscoveryReport report =
                new MultiCompanyDiscoveryService.DiscoveryReport(
                        List.of(sampleJob()),
                        List.of(sampleCompanyResult())
                );

        when(multiCompanyService.discoverFromCompanies(
                List.of("gitlab", "figma")))
                .thenReturn(report);

        buildMvc(new MultiCompanyDiscoveryController(multiCompanyService))
                .perform(get("/api/discovery/greenhouse/multiple")
                        .param("boards", "gitlab", "figma"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobs[0].title")
                        .value("Junior Java Developer"))
                .andExpect(jsonPath("$.companies[0].boardToken")
                        .value("gitlab"))
                .andExpect(jsonPath("$.companies[0].status")
                        .value("SUCCESS"));

        verify(multiCompanyService)
                .discoverFromCompanies(List.of("gitlab", "figma"));
    }

    @Test
    void shouldDiscoverAllRegisteredBoards() throws Exception {

        when(boardRegistry.getConfiguredBoards())
                .thenReturn(List.of(
                        gitLabBoard(),
                        new GreenhouseBoardRegistry.EmployerBoard(
                                "Figma",
                                "figma",
                                "https://www.figma.com/careers/"
                        )
                ));

        when(multiCompanyService.discoverFromCompanies(
                List.of("gitlab", "figma")))
                .thenReturn(
                        new MultiCompanyDiscoveryService.DiscoveryReport(
                                List.of(sampleJob()),
                                List.of(sampleCompanyResult())
                        )
                );

        buildMvc(new RegisteredGreenhouseDiscoveryController(
                boardRegistry,
                multiCompanyService,
                importService
        ))
                .perform(get("/api/discovery/greenhouse/registered"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobs[0].title")
                        .value("Junior Java Developer"))
                .andExpect(jsonPath("$.companies[0].status")
                        .value("SUCCESS"));

        verify(boardRegistry).getConfiguredBoards();

        verify(multiCompanyService)
                .discoverFromCompanies(List.of("gitlab", "figma"));
    }

    @Test
    void shouldTriggerRegisteredJobImport() throws Exception {

        GreenhouseJobImportService.ImportReport report =
                new GreenhouseJobImportService.ImportReport(
                        1,
                        1,
                        0,
                        0,
                        0,
                        List.of("Junior Java Developer - GitLab"),
                        List.of(sampleCompanyResult())
                );

        when(importService.importRegisteredJobs())
                .thenReturn(report);

        buildMvc(new RegisteredGreenhouseDiscoveryController(
                boardRegistry,
                multiCompanyService,
                importService
        ))
                .perform(post("/api/discovery/greenhouse/registered/import"))
                .andExpect(status().isOk());

        verify(importService).importRegisteredJobs();
    }
}