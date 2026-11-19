
package com.cloudsense.controlplane.application.service;

import com.cloudsense.controlplane.application.dto.RegisterApplicationRequest;
import com.cloudsense.controlplane.application.entity.ApplicationEntity;
import com.cloudsense.controlplane.application.model.HostedApplication;
import com.cloudsense.controlplane.application.repository.ApplicationRepository;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class ApplicationService {

    private final ApplicationRepository repository;

    public ApplicationService(ApplicationRepository repository) {
        this.repository = repository;
    }

    public HostedApplication register(RegisterApplicationRequest request) {

        ApplicationEntity entity = new ApplicationEntity(
                UUID.randomUUID(),
                request.name(),
                request.image(),
                request.cpu(),
                request.memory(),
                "REGISTERED");

        ApplicationEntity saved = repository.save(entity);

        return toModel(saved);
    }

    public List<HostedApplication> getAll() {
        return repository.findAll()
                .stream()
                .map(this::toModel)
                .toList();
    }

    private HostedApplication toModel(ApplicationEntity entity) {
        return new HostedApplication(
                entity.getId(),
                entity.getName(),
                entity.getImage(),
                entity.getCpu(),
                entity.getMemory(),
                entity.getStatus());
    }
}
