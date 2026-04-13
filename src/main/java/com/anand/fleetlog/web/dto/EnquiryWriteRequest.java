package com.anand.fleetlog.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record EnquiryWriteRequest(
    String date,
    String vehicle,
    String tonnage,
    @JsonProperty("driverContact") String driverContact,
    String location,
    String destination) {}
