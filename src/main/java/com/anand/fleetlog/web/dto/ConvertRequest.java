package com.anand.fleetlog.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ConvertRequest(
    String rate,
    String margin,
    String party,
    String advance,
    String balance,
    String commission,
    @JsonProperty("from") String fromPlace,
    @JsonProperty("driverName") String driverName,
    @JsonProperty("ownerContact") String ownerContact,
    @JsonProperty("ownerName") String ownerName) {}
