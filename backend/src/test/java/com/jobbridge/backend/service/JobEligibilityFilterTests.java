
package com.jobbridge.backend.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JobEligibilityFilterTests {

    private final JobEligibilityFilter filter =
            new JobEligibilityFilter();

    @Test
    void shouldIdentifyFresherRole() {

        assertEquals(
                JobEligibilityFilter.Eligibility.ELIGIBLE,
                filter.classifyExperience(
                        "Java Developer - Fresher",
                        "We welcome fresh graduates."
                )
        );
    }

    @Test
    void shouldIdentifyEntryLevelRole() {

        assertEquals(
                JobEligibilityFilter.Eligibility.ELIGIBLE,
                filter.classifyExperience(
                        "Software Engineer",
                        "Experience required: 0-1 years."
                )
        );
    }

    @Test
    void shouldRejectExperiencedRole() {

        assertEquals(
                JobEligibilityFilter.Eligibility.NOT_ELIGIBLE,
                filter.classifyExperience(
                        "Backend Developer",
                        "Candidates must have 3+ years of experience."
                )
        );
    }

    @Test
    void shouldRejectSeniorRole() {

        assertEquals(
                JobEligibilityFilter.Eligibility.NOT_ELIGIBLE,
                filter.classifyExperience(
                        "Senior Software Engineer",
                        "Strong backend development skills required."
                )
        );
    }

    @Test
    void shouldKeepUnclearRoleForReview() {

        assertEquals(
                JobEligibilityFilter.Eligibility.UNCLEAR,
                filter.classifyExperience(
                        "Python Developer",
                        "Strong programming and problem-solving skills."
                )
        );
    }
    @Test
    void shouldRejectStaffSoftwareEngineer() {

        assertEquals(
                JobEligibilityFilter.Eligibility.NOT_ELIGIBLE,
                filter.classifyExperience(
                        "Staff Software Engineer, AI Engineering",
                        "Experience in backend engineering required."
                )
        );
    }
    @Test
    void shouldAcceptZeroToTwoYears() {

        assertEquals(
                JobEligibilityFilter.Eligibility.ELIGIBLE,
                filter.classifyExperience(
                        "Junior Java Developer",
                        "Experience required: 0-2 years."
                )
        );
    }

    @Test
    void shouldKeepOneToTwoYearsUnclear() {

        assertEquals(
                JobEligibilityFilter.Eligibility.UNCLEAR,
                filter.classifyExperience(
                        "Software Developer",
                        "Experience required: 1-2 years."
                )
        );
    }

    @Test
    void shouldRejectTwoToFiveYears() {

        assertEquals(
                JobEligibilityFilter.Eligibility.NOT_ELIGIBLE,
                filter.classifyExperience(
                        "Backend Developer",
                        "Experience required: 2-5 years."
                )
        );
    }
}
