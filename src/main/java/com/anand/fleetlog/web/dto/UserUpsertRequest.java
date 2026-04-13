package com.anand.fleetlog.web.dto;

import jakarta.validation.constraints.NotBlank;

public record UserUpsertRequest(
    @NotBlank String name, @NotBlank String loginId, @NotBlank String password) {}
