
package com.jobbridge.backend.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;

@Service
public class MultiCompanyDiscoveryService {

    private final GreenhouseJobDiscoveryService discoveryService;

    public MultiCompanyDiscoveryService(
            GreenhouseJobDiscoveryService discoveryService) {
        this.discoveryService = discoveryService;
    }

    public DiscoveryReport discoverFromCompanies(
            List<String> boardTokens) {

        Map<String, GreenhouseJobDiscoveryService.DiscoveredJob> uniqueJobs =
                new LinkedHashMap<>();

        List<CompanyResult> companyResults = new ArrayList<>();

        if (boardTokens == null || boardTokens.isEmpty()) {
            return new DiscoveryReport(
                    new ArrayList<>(),
                    companyResults
            );
        }

        Set<String> processedTokens = new LinkedHashSet<>();

        for (String boardToken : boardTokens) {

            if (boardToken == null || boardToken.isBlank()) {
                companyResults.add(new CompanyResult(
                        "UNKNOWN",
                        "FAILED",
                        0,
                        "Board token is missing."
                ));
                continue;
            }

            String normalizedToken = boardToken.trim().toLowerCase();

            if (!processedTokens.add(normalizedToken)) {
                continue;
            }

            try {
                List<GreenhouseJobDiscoveryService.DiscoveredJob> jobs =
                        discoveryService.discoverJobs(normalizedToken);

                for (GreenhouseJobDiscoveryService.DiscoveredJob job : jobs) {

                    if (job.applicationUrl() == null
                            || job.applicationUrl().isBlank()) {
                        continue;
                    }

                    String uniqueKey = job.applicationUrl()
                            .trim()
                            .toLowerCase();

                    uniqueJobs.putIfAbsent(uniqueKey, job);
                }

                companyResults.add(new CompanyResult(
                        normalizedToken,
                        "SUCCESS",
                        jobs.size(),
                        "Board fetched successfully."
                ));

            } catch (Exception e) {

                companyResults.add(new CompanyResult(
                        normalizedToken,
                        "FAILED",
                        0,
                        "Unable to fetch jobs from this company board."
                ));
            }
        }

        return new DiscoveryReport(
                new ArrayList<>(uniqueJobs.values()),
                companyResults
        );
    }

    public record CompanyResult(
            String boardToken,
            String status,
            int jobsFound,
            String message
    ) {}

    public record DiscoveryReport(
            List<GreenhouseJobDiscoveryService.DiscoveredJob> jobs,
            List<CompanyResult> companies
    ) {}
}
