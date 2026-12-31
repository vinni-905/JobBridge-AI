
package com.jobbridge.backend.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Service
public class GreenhouseJobParser {

    private final JsonMapper jsonMapper = new JsonMapper();

    public List<JsonNode> parseJobs(String jsonResponse) {

        List<JsonNode> jobs = new ArrayList<>();

        if (jsonResponse == null || jsonResponse.isBlank()) {
            return jobs;
        }

        JsonNode root = jsonMapper.readTree(jsonResponse);
        JsonNode jobArray = root.path("jobs");

        if (!jobArray.isArray()) {
            return jobs;
        }

        for (JsonNode job : jobArray) {
            jobs.add(job);
        }

        return jobs;
    }

    public String getTitle(JsonNode job) {
        return job.path("title").asString("");
    }

    public String getCompanyName(JsonNode job) {
        return job.path("company_name").asString("");
    }



    public String getLocation(JsonNode job) {

    List<String> locations = new ArrayList<>();

    String mainLocation = job.path("location")
            .path("name")
            .asString("");

    addIfPresent(locations, mainLocation);

    JsonNode offices = job.path("offices");

    if (offices.isArray()) {

        for (JsonNode office : offices) {

            String officeName = office.path("name")
                    .asString("");

            String officeLocation = office.path("location")
                    .asString("");

            // Avoid adding a country already present
            // in the main location.
            if (!mainLocation.toLowerCase()
                    .contains(officeName.toLowerCase())) {

                addIfPresent(locations, officeName);
            }

            if (!officeLocation.isBlank()
                    && !mainLocation.toLowerCase()
                    .contains(officeLocation.toLowerCase())) {

                addIfPresent(locations, officeLocation);
            }
        }
    }

    return String.join(", ", locations);
}

    public List<String> getOfficeLocations(JsonNode job) {

        List<String> officeLocations = new ArrayList<>();

        JsonNode offices = job.path("offices");

        if (!offices.isArray()) {
            return officeLocations;
        }

        for (JsonNode office : offices) {

            String officeName = office.path("name")
                    .asString("");

            String officeLocation = office.path("location")
                    .asString("");

            String combined = officeName;

            if (!officeLocation.isBlank()) {
                combined = combined.isBlank()
                        ? officeLocation
                        : combined + " - " + officeLocation;
            }

            addIfPresent(officeLocations, combined);
        }

        return officeLocations;
    }

    private void addIfPresent(List<String> values, String value) {

        if (value != null && !value.isBlank()
                && !values.contains(value.trim())) {

            values.add(value.trim());
        }
    }

    public String getDescription(JsonNode job) {
        return job.path("content").asString("");
    }

    public String getJobUrl(JsonNode job) {
        return job.path("absolute_url").asString("");
    }

    public String getUpdatedAt(JsonNode job) {
        return job.path("updated_at").asString("");
    }
}
