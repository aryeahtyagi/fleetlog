package com.anand.fleetlog.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record VehicleEnquiryDto(
    long id,
    String date,
    String vehicle,
    String tonnage,
    @JsonProperty("driverContact") String driverContact,
    String location,
    String destination,
    UserSummaryDto recordedBy,
    String status,
    String createdAt) {}
