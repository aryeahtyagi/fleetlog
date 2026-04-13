package com.anand.fleetlog.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record SessionUserDto(
    @JsonProperty("uid") long uid,
    String loginId,
    String name,
    String role,
    String color) {}
