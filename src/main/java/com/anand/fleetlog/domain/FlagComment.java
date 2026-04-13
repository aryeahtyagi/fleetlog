package com.anand.fleetlog.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "flag_comment")
public class FlagComment {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "load_id", nullable = false)
  private ConfirmedLoad load;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "author_id", nullable = false)
  private AppUser author;

  @Column(nullable = false, length = 4000)
  private String text;

  @Column(name = "posted_at", nullable = false)
  private Instant postedAt = Instant.now();

  public FlagComment() {}

  public FlagComment(ConfirmedLoad load, AppUser author, String text, Instant postedAt) {
    this.load = load;
    this.author = author;
    this.text = text;
    this.postedAt = postedAt;
    load.getFlagComments().add(this);
  }

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public ConfirmedLoad getLoad() {
    return load;
  }

  public void setLoad(ConfirmedLoad load) {
    this.load = load;
  }

  public AppUser getAuthor() {
    return author;
  }

  public void setAuthor(AppUser author) {
    this.author = author;
  }

  public String getText() {
    return text;
  }

  public void setText(String text) {
    this.text = text;
  }

  public Instant getPostedAt() {
    return postedAt;
  }

  public void setPostedAt(Instant postedAt) {
    this.postedAt = postedAt;
  }
}
