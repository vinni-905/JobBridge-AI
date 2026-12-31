
package com.jobbridge.backend.controller;

import java.util.List;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.jobbridge.backend.service.GreenhouseJobDiscoveryService;
import com.jobbridge.backend.service.GreenhouseJobDiscoveryService.DiscoveredJob;

@RestController
@RequestMapping("/api/discovery")
@CrossOrigin(origins = "http://localhost:3000")
public class GreenhouseDiscoveryController {

    private final GreenhouseJobDiscoveryService discoveryService;

    public GreenhouseDiscoveryController(
            GreenhouseJobDiscoveryService discoveryService) {
        this.discoveryService = discoveryService;
    }

    @GetMapping("/greenhouse/{boardToken}/suitable")
    public List<DiscoveredJob> discoverSuitableJobs(
            @PathVariable String boardToken) {

        return discoveryService.discoverJobs(boardToken);
    }
}
