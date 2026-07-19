package com.anand.fleetlog.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "confirmed_load")
public class ConfirmedLoad {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "load_date", nullable = false)
  private LocalDate loadDate;

  @Column(nullable = false, length = 32)
  private String vehicle;

  @Column(length = 32)
  private String tonnage;

  @Column(name = "from_place", length = 200)
  private String fromPlace;

  @Column(name = "to_place", length = 200)
  private String toPlace;

  @Column(length = 32)
  private String rate;

  @Column(name = "rate_type", nullable = false, length = 8)
  private String rateType;

  @Column(length = 32)
  private String margin;

  @Column(length = 200)
  private String party;

  @Column(length = 64)
  private String advance;

  @Column(length = 32)
  private String balance;

  @Column(length = 32)
  private String commission;

  @Column(name = "driver_contact", length = 16)
  private String driverContact;

  @Column(name = "driver_name", length = 120)
  private String driverName;

  @Column(name = "owner_contact", length = 16)
  private String ownerContact;

  @Column(name = "owner_name", length = 120)
  private String ownerName;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "recorded_by_id")
  private AppUser recordedBy;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "edited_by_id")
  private AppUser editedBy;

  @Column(name = "edited_at")
  private Instant editedAt;

  private boolean flagged;

  @Column(name = "flag_type", length = 32)
  private String flagType;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @OneToMany(mappedBy = "load", cascade = CascadeType.ALL, orphanRemoval = true)
  @OrderBy("postedAt ASC")
  private List<FlagComment> flagComments = new ArrayList<>();

  public ConfirmedLoad() {}

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public LocalDate getLoadDate() {
    return loadDate;
  }

  public void setLoadDate(LocalDate loadDate) {
    this.loadDate = loadDate;
  }

  public String getVehicle() {
    return vehicle;
  }

  public void setVehicle(String vehicle) {
    this.vehicle = vehicle;
  }

  public String getTonnage() {
    return tonnage;
  }

  public void setTonnage(String tonnage) {
    this.tonnage = tonnage;
  }

  public String getFromPlace() {
    return fromPlace;
  }

  public void setFromPlace(String fromPlace) {
    this.fromPlace = fromPlace;
  }

  public String getToPlace() {
    return toPlace;
  }

  public void setToPlace(String toPlace) {
    this.toPlace = toPlace;
  }

  public String getRate() {
    return rate;
  }

  public void setRate(String rate) {
    this.rate = rate;
  }

  public String getRateType() {
    return rateType;
  }

  public void setRateType(String rateType) {
    this.rateType = rateType;
  }

  public String getMargin() {
    return margin;
  }

  public void setMargin(String margin) {
    this.margin = margin;
  }

  public String getParty() {
    return party;
  }

  public void setParty(String party) {
    this.party = party;
  }

  public String getAdvance() {
    return advance;
  }

  public void setAdvance(String advance) {
    this.advance = advance;
  }

  public String getBalance() {
    return balance;
  }

  public void setBalance(String balance) {
    this.balance = balance;
  }

  public String getCommission() {
    return commission;
  }

  public void setCommission(String commission) {
    this.commission = commission;
  }

  public String getDriverContact() {
    return driverContact;
  }

  public void setDriverContact(String driverContact) {
    this.driverContact = driverContact;
  }

  public String getDriverName() {
    return driverName;
  }

  public void setDriverName(String driverName) {
    this.driverName = driverName;
  }

  public String getOwnerContact() {
    return ownerContact;
  }

  public void setOwnerContact(String ownerContact) {
    this.ownerContact = ownerContact;
  }

  public String getOwnerName() {
    return ownerName;
  }

  public void setOwnerName(String ownerName) {
    this.ownerName = ownerName;
  }

  public AppUser getRecordedBy() {
    return recordedBy;
  }

  public void setRecordedBy(AppUser recordedBy) {
    this.recordedBy = recordedBy;
  }

  public AppUser getEditedBy() {
    return editedBy;
  }

  public void setEditedBy(AppUser editedBy) {
    this.editedBy = editedBy;
  }

  public Instant getEditedAt() {
    return editedAt;
  }

  public void setEditedAt(Instant editedAt) {
    this.editedAt = editedAt;
  }

  public boolean isFlagged() {
    return flagged;
  }

  public void setFlagged(boolean flagged) {
    this.flagged = flagged;
  }

  public String getFlagType() {
    return flagType;
  }

  public void setFlagType(String flagType) {
    this.flagType = flagType;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(Instant createdAt) {
    this.createdAt = createdAt;
  }

  public List<FlagComment> getFlagComments() {
    return flagComments;
  }

  public void setFlagComments(List<FlagComment> flagComments) {
    this.flagComments = flagComments;
  }
}
