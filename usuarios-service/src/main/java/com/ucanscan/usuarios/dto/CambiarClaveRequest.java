package com.ucanscan.usuarios.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CambiarClaveRequest(@NotBlank String actual,
                                 @NotBlank @Size(min = 8, max = 72) String nueva) { }
