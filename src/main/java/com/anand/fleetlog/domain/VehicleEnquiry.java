package com.anand.fleetlog.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "vehicle_enquiry")
public class VehicleEnquiry {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "enquiry_date")
  private LocalDate enquiryDate;

  @Column(nullable = false, length = 32)
  private String vehicle;

  @Column(length = 32)
  private String tonnage;

  @Column(name = "driver_contact", length = 16)
  private String driverContact;

  @Column(length = 200)
  private String location;

  @Column(length = 200)
  private String destination;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "recorded_by_id")
  private AppUser recordedBy;

  @Column(nullable = false, length = 16)
  private String status = "open";

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  public VehicleEnquiry() {}

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public LocalDate getEnquiryDate() {
    return enquiryDate;
  }

  public void setEnquiryDate(LocalDate enquiryDate) {
    this.enquiryDate = enquiryDate;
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

  public String getDriverContact() {
    return driverContact;
  }

  public void setDriverContact(String driverContact) {
    this.driverContact = driverContact;
  }

  public String getLocation() {
    return location;
  }

  public void setLocation(String location) {
    this.location = location;
  }

  public String getDestination() {
    return destination;
  }

  public void setDestination(String destination) {
    this.destination = destination;
  }

  public AppUser getRecordedBy() {
    return recordedBy;
  }

  public void setRecordedBy(AppUser recordedBy) {
    this.recordedBy = recordedBy;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(Instant createdAt) {
    this.createdAt = createdAt;
  }
}
