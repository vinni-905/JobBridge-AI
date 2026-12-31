
package com.jobbridge.backend.service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import org.springframework.stereotype.Service;

@Service
public class GreenhouseJobFetcher {

    private final HttpClient httpClient;

    public GreenhouseJobFetcher() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public String fetchJobs(String boardToken) {

        if (boardToken == null
                || !boardToken.matches("[a-zA-Z0-9_-]+")) {

            throw new IllegalArgumentException(
                    "Invalid Greenhouse board token."
            );
        }

        String url = "https://boards-api.greenhouse.io/v1/boards/"
                + boardToken + "/jobs?content=true";

        RuntimeException lastError = null;

        // Maximum two attempts.
        for (int attempt = 1; attempt <= 2; attempt++) {

            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .timeout(Duration.ofSeconds(20))
                        .header("Accept", "application/json")
                        .header("User-Agent", "JobBridgeAI/1.0")
                        .GET()
                        .build();

                HttpResponse<String> response = httpClient.send(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                );

                int status = response.statusCode();

                if (status == 200) {
                    return response.body();
                }

                RuntimeException error = new RuntimeException(
                        "Greenhouse API returned HTTP " + status
                );

                // Retry only rate limits and server-side errors.
                if (status != 429 && status < 500) {
                    throw error;
                }

                lastError = error;

            } catch (InterruptedException e) {

                Thread.currentThread().interrupt();

                throw new RuntimeException(
                        "Job fetching was interrupted.", e
                );

            } catch (IOException e) {

                lastError = new RuntimeException(
                        "Unable to fetch Greenhouse jobs.", e
                );

            }

            // Short delay before the second attempt.
            if (attempt == 1) {
                waitBeforeRetry();
            }
        }

        throw new RuntimeException(
                "Greenhouse job fetching failed after two attempts.",
                lastError
        );
    }

    private void waitBeforeRetry() {
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            throw new RuntimeException(
                    "Job fetching retry was interrupted.", e
            );
        }
    }
}
