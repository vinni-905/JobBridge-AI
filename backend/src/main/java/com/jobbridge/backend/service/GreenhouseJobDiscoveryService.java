
package com.jobbridge.backend.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import tools.jackson.databind.JsonNode;

@Service
public class GreenhouseJobDiscoveryService {

    private final GreenhouseJobFetcher fetcher;
    private final GreenhouseJobParser parser;
    private final JobEligibilityFilter eligibilityFilter;

    public GreenhouseJobDiscoveryService(
            GreenhouseJobFetcher fetcher,
            GreenhouseJobParser parser,
            JobEligibilityFilter eligibilityFilter) {

        this.fetcher = fetcher;
        this.parser = parser;
        this.eligibilityFilter = eligibilityFilter;
    }

    public List<DiscoveredJob> discoverJobs(String boardToken) {

        String response = fetcher.fetchJobs(boardToken);

        List<JsonNode> jobs = parser.parseJobs(response);

        List<DiscoveredJob> discoveredJobs = new ArrayList<>();

        for (JsonNode job : jobs) {

            String title = parser.getTitle(job);
            String company = parser.getCompanyName(job);
            String location = parser.getLocation(job);
            String description = parser.getDescription(job);
            String url = parser.getJobUrl(job);

            if (!eligibilityFilter.isTargetRole(title)) {
                continue;
            }

            if (!eligibilityFilter.isTargetLocation(location)) {
                continue;
            }

           JobEligibilityFilter.Eligibility experience =
        eligibilityFilter.classifyExperience(
                title,
                description
        );

// Exclude jobs explicitly classified as NOT_ELIGIBLE.
if (experience == JobEligibilityFilter.Eligibility.NOT_ELIGIBLE) {
    continue;
}

discoveredJobs.add(new DiscoveredJob(
        title,
        company,
        location,
        url,
        experience
));


        }

        return discoveredJobs;
    }

    public record DiscoveredJob(
            String title,
            String company,
            String location,
            String applicationUrl,
            JobEligibilityFilter.Eligibility experienceEligibility
    ) {}
}
