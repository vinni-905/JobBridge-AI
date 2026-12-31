
package com.jobbridge.backend.controller;

import java.util.List;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.jobbridge.backend.service.GreenhouseBoardRegistry;
import com.jobbridge.backend.service.GreenhouseJobImportService;
import com.jobbridge.backend.service.MultiCompanyDiscoveryService;

@RestController
@RequestMapping("/api/discovery/greenhouse")
@CrossOrigin(origins = "http://localhost:3000")
public class RegisteredGreenhouseDiscoveryController {

    private final GreenhouseBoardRegistry boardRegistry;
    private final MultiCompanyDiscoveryService discoveryService;
    private final GreenhouseJobImportService importService;

    public RegisteredGreenhouseDiscoveryController(
            GreenhouseBoardRegistry boardRegistry,
            MultiCompanyDiscoveryService discoveryService,
            GreenhouseJobImportService importService) {

        this.boardRegistry = boardRegistry;
        this.discoveryService = discoveryService;
        this.importService = importService;
    }

    @GetMapping("/registered")
    public MultiCompanyDiscoveryService.DiscoveryReport discoverRegisteredBoards() {

        List<String> tokens = boardRegistry.getConfiguredBoards()
                .stream()
                .map(GreenhouseBoardRegistry.EmployerBoard::boardToken)
                .toList();

        return discoveryService.discoverFromCompanies(tokens);
    }

    @PostMapping("/registered/import")
    public GreenhouseJobImportService.ImportReport importRegisteredJobs() {
        return importService.importRegisteredJobs();
    }
}
