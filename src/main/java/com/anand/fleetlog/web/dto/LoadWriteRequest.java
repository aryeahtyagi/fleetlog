package com.anand.fleetlog.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record LoadWriteRequest(
    String date,
    String vehicle,
    String tonnage,
    @JsonProperty("from") String fromPlace,
    @JsonProperty("to") String toPlace,
    String rate,
    String rateType,
    String margin,
    String party,
    String advance,
    String balance,
    String commission,
    @JsonProperty("driverContact") String driverContact,
    @JsonProperty("driverName") String driverName,
    @JsonProperty("ownerContact") String ownerContact,
    @JsonProperty("ownerName") String ownerName) {}
