
package com.cloudsense.controlplane.application.controller;

import com.cloudsense.controlplane.application.dto.RegisterApplicationRequest;
import com.cloudsense.controlplane.application.model.HostedApplication;
import com.cloudsense.controlplane.application.service.ApplicationService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/applications")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HostedApplication register(
            @Valid @RequestBody RegisterApplicationRequest request) {

        return applicationService.register(request);
    }

    @GetMapping
    public List<HostedApplication> getAll() {
        return applicationService.getAll();
    }
}
