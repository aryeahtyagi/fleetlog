package com.anand.fleetlog.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record VehicleRowDto(
    long id, String no, @JsonProperty("ownerContact") String ownerContact, @JsonProperty("ownerName") String ownerName) {}
