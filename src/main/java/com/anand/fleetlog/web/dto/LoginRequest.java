package com.anand.fleetlog.web.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
    @NotBlank String loginId, @NotBlank String password) {}
