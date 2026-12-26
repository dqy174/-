package com.campusquota.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CancelActivityRequest {
    @NotBlank @Size(max = 500) private String reason;
}
