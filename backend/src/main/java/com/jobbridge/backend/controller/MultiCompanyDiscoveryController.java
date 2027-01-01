
package com.jobbridge.backend.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.jobbridge.backend.service.MultiCompanyDiscoveryService;
import com.jobbridge.backend.service.MultiCompanyDiscoveryService.DiscoveryReport;

@RestController
@RequestMapping("/api/discovery")
public class MultiCompanyDiscoveryController {

    private final MultiCompanyDiscoveryService discoveryService;

    public MultiCompanyDiscoveryController(
            MultiCompanyDiscoveryService discoveryService) {
        this.discoveryService = discoveryService;
    }

    @GetMapping("/greenhouse/multiple")
    public DiscoveryReport discoverMultipleCompanies(
            @RequestParam List<String> boards) {

        return discoveryService.discoverFromCompanies(boards);
    }
}
