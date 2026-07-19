package com.anand.fleetlog.web.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ConfirmedLoadDto(
    long id,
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
    @JsonProperty("ownerName") String ownerName,
    UserSummaryDto recordedBy,
    boolean flagged,
    String flagType,
    List<FlagCommentDto> flagComments,
    String createdAt,
    EditedByDto editedBy,
    String editedAt) {

  public record EditedByDto(@JsonProperty("uid") long uid, String name) {}
}
