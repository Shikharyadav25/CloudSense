
package com.cloudsense.controlplane.application.model;

import java.util.UUID;

public record HostedApplication(
        UUID id,
        String name,
        String image,
        String cpu,
        String memory,
        String status) {
}
