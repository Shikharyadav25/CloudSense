package com.cloudsense.controlplane.application.entity;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "applications")
public class ApplicationEntity {

    @Id
    private UUID id;

    private String name;
    private String image;
    private String cpu;
    private String memory;
    private String status;

    protected ApplicationEntity() {
        // Required by JPA
    }

    public ApplicationEntity(
            UUID id,
            String name,
            String image,
            String cpu,
            String memory,
            String status) {

        this.id = id;
        this.name = name;
        this.image = image;
        this.cpu = cpu;
        this.memory = memory;
        this.status = status;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getImage() {
        return image;
    }

    public String getCpu() {
        return cpu;
    }

    public String getMemory() {
        return memory;
    }

    public String getStatus() {
        return status;
    }
}
