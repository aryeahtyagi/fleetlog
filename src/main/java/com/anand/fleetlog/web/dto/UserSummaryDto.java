package com.anand.fleetlog.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record UserSummaryDto(
    @JsonProperty("uid") long uid, String name, String color) {}
