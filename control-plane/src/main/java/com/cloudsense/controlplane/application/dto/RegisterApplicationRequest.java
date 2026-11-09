
package com.cloudsense.controlplane.application.dto;

import jakarta.validation.constraints.NotBlank;

public record RegisterApplicationRequest(
        @NotBlank String name,
        @NotBlank String image,
        @NotBlank String cpu,
        @NotBlank String memory) {
}
