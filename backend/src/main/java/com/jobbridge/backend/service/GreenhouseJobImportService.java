
package com.jobbridge.backend.service;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import com.jobbridge.backend.entity.Job;
import com.jobbridge.backend.repository.JobRepository;

@Service
public class GreenhouseJobImportService {

    private final GreenhouseBoardRegistry boardRegistry;
    private final MultiCompanyDiscoveryService discoveryService;
    private final JobRepository jobRepository;

    public GreenhouseJobImportService(
            GreenhouseBoardRegistry boardRegistry,
            MultiCompanyDiscoveryService discoveryService,
            JobRepository jobRepository) {

        this.boardRegistry = boardRegistry;
        this.discoveryService = discoveryService;
        this.jobRepository = jobRepository;
    }

    public ImportReport importRegisteredJobs() {

        List<String> tokens = boardRegistry.getConfiguredBoards()
                .stream()
                .map(GreenhouseBoardRegistry.EmployerBoard::boardToken)
                .toList();

        MultiCompanyDiscoveryService.DiscoveryReport report =
                discoveryService.discoverFromCompanies(tokens);

        int imported = 0;
        int duplicates = 0;
        int rejected = 0;
        int failed = 0;

        List<String> importedTitles = new ArrayList<>();

        for (GreenhouseJobDiscoveryService.DiscoveredJob discovered
                : report.jobs()) {

            String title = discovered.title();
            String company = discovered.company();
            String location = discovered.location();
            String url = discovered.applicationUrl();

            if (title == null || title.isBlank()
                    || company == null || company.isBlank()
                    || url == null || !isValidGreenhouseUrl(url)) {

                rejected++;
                continue;
            }

            title = title.trim();
            company = company.trim();
            url = url.trim();

            if (jobRepository.existsBySourceUrlIgnoreCase(url)) {
                duplicates++;
                continue;
            }

            if (location != null && !location.isBlank()) {

                Optional<Job> existing =
                        jobRepository
                                .findByTitleIgnoreCaseAndCompanyNameIgnoreCaseAndLocationIgnoreCase(
                                        title,
                                        company,
                                        location.trim()
                                );

                if (existing.isPresent()) {
                    duplicates++;
                    continue;
                }
            }

            Job job = new Job();

            job.setTitle(title);
            job.setCompanyName(company);
            job.setLocation(location);
            job.setSourceName("Greenhouse");
            job.setSourceUrl(url);

            job.setExperienceLevel(
                    discovered.experienceEligibility() == null
                            ? "UNCLEAR"
                            : discovered.experienceEligibility().name()
            );

            // External listings are never automatically verified.
            job.setStatus("UNVERIFIED");
            try {
                jobRepository.saveAndFlush(job);
                imported++;
                importedTitles.add(title + " - " + company);

            } catch (DataIntegrityViolationException e) {

                // Check whether another request already inserted this URL.
                if (jobRepository.existsBySourceUrlIgnoreCase(url)) {
                    duplicates++;
                } else {
                    failed++;
                }

            } catch (Exception e) {
                failed++;
            }
        }

        return new ImportReport(
                report.jobs().size(),
                imported,
                duplicates,
                rejected,
                failed,
                importedTitles,
                report.companies()
        );
    }

    private boolean isValidGreenhouseUrl(String value) {

        try {
            URI uri = URI.create(value.trim());

            String host = uri.getHost();

            return "https".equalsIgnoreCase(uri.getScheme())
                    && host != null
                    && (
                        host.equalsIgnoreCase("job-boards.greenhouse.io")
                        || host.equalsIgnoreCase("boards.greenhouse.io")
                    );

        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public static final class ImportReport {

        private final int discovered;
        private final int imported;
        private final int duplicatesSkipped;
        private final int rejected;
        private final int failed;
        private final List<String> importedJobs;
        private final List<MultiCompanyDiscoveryService.CompanyResult> companies;

        public ImportReport(
                int discovered,
                int imported,
                int duplicatesSkipped,
                int rejected,
                int failed,
                List<String> importedJobs,
                List<MultiCompanyDiscoveryService.CompanyResult> companies) {

            this.discovered = discovered;
            this.imported = imported;
            this.duplicatesSkipped = duplicatesSkipped;
            this.rejected = rejected;
            this.failed = failed;
            this.importedJobs = importedJobs;
            this.companies = companies;
        }

        public int discovered() {
            return discovered;
        }

        public int imported() {
            return imported;
        }

        public int duplicatesSkipped() {
            return duplicatesSkipped;
        }

        public int rejected() {
            return rejected;
        }

        public int failed() {
            return failed;
        }

        public List<String> importedJobs() {
            return importedJobs;
        }

        public List<MultiCompanyDiscoveryService.CompanyResult> companies() {
            return companies;
        }
    }
}
