
package com.cloudsense.controlplane.application.service;

import com.cloudsense.controlplane.application.dto.RegisterApplicationRequest;
import com.cloudsense.controlplane.application.model.HostedApplication;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ApplicationService {

    private final Map<UUID, HostedApplication> applications = new ConcurrentHashMap<>();

    public HostedApplication register(RegisterApplicationRequest request) {

        HostedApplication application = new HostedApplication(
                UUID.randomUUID(),
                request.name(),
                request.image(),
                request.cpu(),
                request.memory(),
                "REGISTERED");

        applications.put(application.id(), application);

        return application;
    }

    public List<HostedApplication> getAll() {
        return List.copyOf(applications.values());
    }
}
