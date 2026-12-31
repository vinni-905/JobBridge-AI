
package com.jobbridge.backend.service;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

@Service
public class JobEligibilityFilter {

    private static final Set<String> TARGET_LOCATIONS = Set.of(
            "hyderabad",
            "bengaluru",
            "bangalore",
            "india",
            "gurugram",
            "gurgaon",
            "pune",
            "chennai",
            "noida"
    );

    private static final Set<String> TARGET_ROLES = Set.of(
            "java",
            "python",
            "backend",
            "software developer",
            "software engineer",
            "full stack",
            "graduate engineer",
            "associate software engineer"
    );

    private static final Pattern EXPERIENCE_RANGE = Pattern.compile(
            "\\b(\\d+)\\s*(?:-|–|—|to)\\s*(\\d+)\\s*years?\\b"
    );

    private static final Pattern EXPERIENCE_MINIMUM = Pattern.compile(
            "\\b(?:at least\\s+|minimum(?: of)?\\s+)?"
            + "(\\d+)\\s*\\+\\s*years?\\b"
            + "|\\b(?:at least\\s+|minimum(?: of)?\\s+)"
            + "(\\d+)\\s*years?\\b"
    );

    public enum Eligibility {
        ELIGIBLE,
        UNCLEAR,
        NOT_ELIGIBLE
    }

    public boolean isTargetLocation(String location) {

        if (location == null || location.isBlank()) {
            return false;
        }

        String value = location.toLowerCase(Locale.ROOT);

        return TARGET_LOCATIONS.stream()
                .anyMatch(target ->
                        Pattern.compile(
                                "\\b" + Pattern.quote(target) + "\\b"
                        ).matcher(value).find()
                );
    }

    public boolean isTargetRole(String title) {

        if (title == null || title.isBlank()) {
            return false;
        }

        String value = title.toLowerCase(Locale.ROOT);

        return TARGET_ROLES.stream()
                .anyMatch(value::contains);
    }

    public Eligibility classifyExperience(
            String title,
            String description) {

        String jobTitle = title == null
                ? ""
                : title.toLowerCase(Locale.ROOT);

        String jobDescription = description == null
                ? ""
                : description.toLowerCase(Locale.ROOT);

        String text = jobTitle + " " + jobDescription;

        // Reject clearly senior job titles.
        if (jobTitle.contains("senior")
                || jobTitle.contains("staff")
                || jobTitle.contains("principal engineer")
                || jobTitle.contains("engineering manager")
                || jobTitle.contains("director")) {

            return Eligibility.NOT_ELIGIBLE;
        }

        // Check experience ranges using the minimum required years.
        Matcher rangeMatcher = EXPERIENCE_RANGE.matcher(text);

        StringBuffer textWithoutRanges = new StringBuffer();

        while (rangeMatcher.find()) {

            int minimumYears = Integer.parseInt(
                    rangeMatcher.group(1)
            );

            int maximumYears = Integer.parseInt(
                    rangeMatcher.group(2)
            );

            if (minimumYears >= 2) {
                return Eligibility.NOT_ELIGIBLE;
            }

            if (minimumYears == 0 && maximumYears <= 2) {
                rangeMatcher.appendReplacement(
                        textWithoutRanges, " "
                );
                continue;
            }

            if (minimumYears == 1 && maximumYears <= 2) {
                return Eligibility.UNCLEAR;
            }

            rangeMatcher.appendReplacement(
                    textWithoutRanges, " "
            );
        }

        rangeMatcher.appendTail(textWithoutRanges);

        // Check explicit minimum requirements such as 2+ years.
        Matcher minimumMatcher =
                EXPERIENCE_MINIMUM.matcher(textWithoutRanges);

        while (minimumMatcher.find()) {

            String yearsText = minimumMatcher.group(1) != null
                    ? minimumMatcher.group(1)
                    : minimumMatcher.group(2);

            int years = Integer.parseInt(yearsText);

            if (years >= 2) {
                return Eligibility.NOT_ELIGIBLE;
            }
        }

        // Explicit fresher / entry-level indicators.
        boolean fresherKeyword =
                text.contains("fresher")
                || text.contains("entry level")
                || text.contains("entry-level")
                || text.contains("new grad")
                || text.contains("new graduate")
                || text.contains("recent graduate")
                || text.contains("0-1 years")
                || text.contains("0–1 years")
                || text.contains("0 to 1 years")
                || text.contains("0-2 years")
                || text.contains("0–2 years")
                || text.contains("0 to 2 years");

        if (fresherKeyword) {
            return Eligibility.ELIGIBLE;
        }

        return Eligibility.UNCLEAR;
    }
}
