
package com.jobbridge.backend.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.jobbridge.backend.service.GreenhouseJobFetcher;

@RestController
@RequestMapping("/api/discovery")
@CrossOrigin(origins = "http://localhost:3000")
public class DiscoveryController {

    private final GreenhouseJobFetcher greenhouseJobFetcher;

    public DiscoveryController(GreenhouseJobFetcher greenhouseJobFetcher) {
        this.greenhouseJobFetcher = greenhouseJobFetcher;
    }

    @GetMapping("/greenhouse/raw/{boardToken}")
    public ResponseEntity<String> fetchGreenhouseJobs(
            @PathVariable String boardToken) {

        String jobs = greenhouseJobFetcher.fetchJobs(boardToken);

        return ResponseEntity.ok(jobs);
    }
}
