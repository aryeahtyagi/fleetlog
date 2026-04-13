package com.anand.fleetlog.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "owner_master")
public class OwnerMaster {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true, length = 16)
  private String contact;

  @Column(nullable = false, length = 120)
  private String name;

  public OwnerMaster() {}

  public OwnerMaster(String contact, String name) {
    this.contact = contact;
    this.name = name;
  }

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public String getContact() {
    return contact;
  }

  public void setContact(String contact) {
    this.contact = contact;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }
}
