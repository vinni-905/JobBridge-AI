
package com.jobbridge.backend.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class GreenhouseBoardRegistry {

    private final String configuredBoards;

    public GreenhouseBoardRegistry(
            @Value("${jobbridge.greenhouse.boards:}")
            String configuredBoards) {
        this.configuredBoards = configuredBoards;
    }

    public List<EmployerBoard> getConfiguredBoards() {

        List<EmployerBoard> boards = new ArrayList<>();

        if (configuredBoards == null || configuredBoards.isBlank()) {
            return boards;
        }

        for (String entry : configuredBoards.split(",")) {

            String[] parts = entry.trim().split("\\|", 3);

            if (parts.length != 3) {
                continue;
            }

            String company = parts[0].trim();
            String token = parts[1].trim();
            String careersUrl = parts[2].trim();

            if (!company.isBlank()
                    && token.matches("[a-zA-Z0-9_-]+")
                    && careersUrl.startsWith("https://")) {

                boards.add(new EmployerBoard(
                        company,
                        token,
                        careersUrl
                ));
            }
        }

        return boards;
    }

    public record EmployerBoard(
            String companyName,
            String boardToken,
            String careersUrl
    ) {}
}
