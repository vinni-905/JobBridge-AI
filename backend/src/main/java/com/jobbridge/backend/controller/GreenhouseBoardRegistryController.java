
package com.jobbridge.backend.controller;

import java.util.List;

import com.jobbridge.backend.service.GreenhouseBoardRegistry;
import com.jobbridge.backend.service.GreenhouseBoardRegistry.EmployerBoard;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/discovery/greenhouse/boards")
@CrossOrigin(origins = "http://localhost:3000")
public class GreenhouseBoardRegistryController {

    private final GreenhouseBoardRegistry boardRegistry;

    public GreenhouseBoardRegistryController(
            GreenhouseBoardRegistry boardRegistry) {
        this.boardRegistry = boardRegistry;
    }

    @GetMapping
    public List<EmployerBoard> getConfiguredBoards() {
        return boardRegistry.getConfiguredBoards();
    }
}
