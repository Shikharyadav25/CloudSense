
package com.cloudsense.controlplane.application.repository;

import com.cloudsense.controlplane.application.entity.ApplicationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ApplicationRepository
        extends JpaRepository<ApplicationEntity, UUID> {
}
