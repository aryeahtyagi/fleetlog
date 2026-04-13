package com.anand.fleetlog.web.dto;

import jakarta.validation.constraints.NotBlank;

public record CommentPostRequest(@NotBlank String text) {}
