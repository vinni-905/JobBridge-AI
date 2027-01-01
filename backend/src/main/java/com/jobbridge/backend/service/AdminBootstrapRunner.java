package com.jobbridge.backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class AdminBootstrapRunner implements ApplicationRunner {

    private final AdminBootstrapService adminBootstrapService;
    private final boolean enabled;
    private final String email;
    private final String password;

    public AdminBootstrapRunner(
            AdminBootstrapService adminBootstrapService,
            @Value("${jobbridge.admin.bootstrap.enabled:false}")
            boolean enabled,
            @Value("${jobbridge.admin.bootstrap.email:}")
            String email,
            @Value("${jobbridge.admin.bootstrap.password:}")
            String password) {

        this.adminBootstrapService = adminBootstrapService;
        this.enabled = enabled;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments arguments) {

        if (!enabled) {
            return;
        }

        adminBootstrapService.bootstrap(email, password);
    }
}