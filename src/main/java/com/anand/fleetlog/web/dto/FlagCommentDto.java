package com.anand.fleetlog.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public record FlagCommentDto(
    long id,
    String text,
    @JsonProperty("userName") String userName,
    @JsonProperty("userColor") String userColor,
    @JsonProperty("userUid") long userUid,
    Instant postedAt) {}
