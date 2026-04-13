package com.anand.fleetlog.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "vehicle_master")
public class VehicleMaster {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "vehicle_no", nullable = false, unique = true, length = 32)
  private String vehicleNo;

  @Column(name = "owner_contact", nullable = false, length = 16)
  private String ownerContact;

  @Column(name = "owner_name", nullable = false, length = 120)
  private String ownerName;

  public VehicleMaster() {}

  public VehicleMaster(String vehicleNo, String ownerContact, String ownerName) {
    this.vehicleNo = vehicleNo;
    this.ownerContact = ownerContact;
    this.ownerName = ownerName;
  }

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public String getVehicleNo() {
    return vehicleNo;
  }

  public void setVehicleNo(String vehicleNo) {
    this.vehicleNo = vehicleNo;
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
}
