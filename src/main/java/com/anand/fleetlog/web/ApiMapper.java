package com.anand.fleetlog.web;

import com.anand.fleetlog.domain.*;
import com.anand.fleetlog.web.dto.*;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;

@Component
public class ApiMapper {

  private static final DateTimeFormatter DAY = DateTimeFormatter.ISO_LOCAL_DATE;

  public UserSummaryDto toSummary(AppUser u) {
    return new UserSummaryDto(u.getId(), u.getName(), u.getColor());
  }

  public SessionUserDto toSession(AppUser u) {
    return new SessionUserDto(
        u.getId(), u.getLoginId(), u.getName(), u.getRole().name().toLowerCase(), u.getColor());
  }

  public ConfirmedLoadDto toDto(ConfirmedLoad l) {
    var edited =
        l.getEditedBy() != null
            ? new ConfirmedLoadDto.EditedByDto(l.getEditedBy().getId(), l.getEditedBy().getName())
            : null;
    var comments =
        l.getFlagComments().stream()
            .map(
                c ->
                    new FlagCommentDto(
                        c.getId(),
                        c.getText(),
                        c.getAuthor().getName(),
                        c.getAuthor().getColor(),
                        c.getAuthor().getId(),
                        c.getPostedAt()))
            .toList();
    return new ConfirmedLoadDto(
        l.getId(),
        l.getLoadDate() != null ? l.getLoadDate().format(DAY) : "",
        l.getVehicle(),
        nullToEmpty(l.getTonnage()),
        nullToEmpty(l.getFromPlace()),
        nullToEmpty(l.getToPlace()),
        nullToEmpty(l.getRate()),
        l.getRateType(),
        nullToEmpty(l.getMargin()),
        l.getParty(),
        nullToEmpty(l.getAdvance()),
        nullToEmpty(l.getBalance()),
        nullToEmpty(l.getCommission()),
        nullToEmpty(l.getDriverContact()),
        nullToEmpty(l.getDriverName()),
        nullToEmpty(l.getOwnerContact()),
        nullToEmpty(l.getOwnerName()),
        toSummary(l.getRecordedBy()),
        l.isFlagged(),
        l.getFlagType() != null ? l.getFlagType() : "",
        comments,
        l.getCreatedAt() != null ? l.getCreatedAt().toString() : "",
        edited,
        l.getEditedAt() != null ? l.getEditedAt().toString() : null);
  }

  public VehicleEnquiryDto toDto(VehicleEnquiry q) {
    return new VehicleEnquiryDto(
        q.getId(),
        q.getEnquiryDate() != null ? q.getEnquiryDate().format(DAY) : "",
        q.getVehicle(),
        nullToEmpty(q.getTonnage()),
        nullToEmpty(q.getDriverContact()),
        nullToEmpty(q.getLocation()),
        nullToEmpty(q.getDestination()),
        toSummary(q.getRecordedBy()),
        q.getStatus(),
        q.getCreatedAt() != null ? q.getCreatedAt().toString() : "");
  }

  private static String nullToEmpty(String s) {
    return s == null ? "" : s;
  }
}
