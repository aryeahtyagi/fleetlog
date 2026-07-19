package com.anand.fleetlog.service;

import com.anand.fleetlog.domain.*;
import com.anand.fleetlog.repo.ConfirmedLoadRepository;
import com.anand.fleetlog.repo.OwnerMasterRepository;
import com.anand.fleetlog.repo.PartyRepository;
import com.anand.fleetlog.repo.VehicleMasterRepository;
import com.anand.fleetlog.security.SecurityUtils;
import com.anand.fleetlog.web.ApiMapper;
import com.anand.fleetlog.web.dto.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
public class ConfirmedLoadService {

  private final ConfirmedLoadRepository loadRepository;
  private final PartyRepository partyRepository;
  private final VehicleMasterRepository vehicleRepository;
  private final OwnerMasterRepository ownerRepository;
  private final ApiMapper mapper;

  public ConfirmedLoadService(
      ConfirmedLoadRepository loadRepository,
      PartyRepository partyRepository,
      VehicleMasterRepository vehicleRepository,
      OwnerMasterRepository ownerRepository,
      ApiMapper mapper) {
    this.loadRepository = loadRepository;
    this.partyRepository = partyRepository;
    this.vehicleRepository = vehicleRepository;
    this.ownerRepository = ownerRepository;
    this.mapper = mapper;
  }

  @Transactional(readOnly = true)
  public List<ConfirmedLoadDto> listAll() {
    return loadRepository.findAllByOrderByLoadDateDescIdDesc().stream()
        .map(mapper::toDto)
        .toList();
  }

  @Transactional(readOnly = true)
  public ConfirmedLoad getEager(Long id) {
    return loadRepository
        .findEagerById(id)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
  }

  @Transactional
  public ConfirmedLoadDto create(LoadWriteRequest req) {
    var user = SecurityUtils.currentUser();
    if (req.vehicle() == null || req.vehicle().isBlank()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vehicle required");
    }
    var l = new ConfirmedLoad();
    apply(l, req);
    l.setRecordedBy(user);
    l.setCreatedAt(Instant.now());
    loadRepository.save(l);
    return mapper.toDto(getEager(l.getId()));
  }

  @Transactional
  public ConfirmedLoadDto update(Long id, LoadWriteRequest req) {
    var current = SecurityUtils.currentUser();
    var l = getEager(id);
    if (current.getRole() != UserRole.ADMIN
        && !l.getRecordedBy().getId().equals(current.getId())) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
    apply(l, req);
    l.setEditedBy(current);
    l.setEditedAt(Instant.now());
    loadRepository.save(l);
    return mapper.toDto(getEager(id));
  }

  @Transactional
  public void delete(Long id) {
    SecurityUtils.requireAdmin(SecurityUtils.currentUser());
    if (!loadRepository.existsById(id)) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
    loadRepository.deleteById(id);
  }

  private void apply(ConfirmedLoad l, LoadWriteRequest req) {
    l.setLoadDate(parseDay(req.date()));
    l.setVehicle(normalizeVehicle(req.vehicle()));
    l.setTonnage(trim(req.tonnage()));
    l.setFromPlace(trim(req.fromPlace()));
    l.setToPlace(trim(req.toPlace()));
    l.setRate(trim(req.rate()));
    l.setRateType(
        req.rateType() != null && !req.rateType().isBlank() ? req.rateType().trim() : "pmt");
    l.setMargin(trim(req.margin()));
    l.setParty(trim(req.party()));
    l.setAdvance(trim(req.advance()));
    l.setBalance(
        req.balance() != null && !req.balance().isBlank() ? req.balance().trim() : "—");
    l.setCommission(trim(req.commission()));
    l.setDriverContact(trim(req.driverContact()));
    l.setDriverName(trim(req.driverName()));
    l.setOwnerContact(trim(req.ownerContact()));
    l.setOwnerName(trim(req.ownerName()));
    syncMasters(l);
  }

  private static String trim(String s) {
    return s == null ? "" : s.trim();
  }

  private static String normalizeVehicle(String raw) {
    var normalized = raw != null ? raw.trim().toUpperCase().replaceAll("[^A-Z0-9]", "") : "";
    if (normalized.length() < 9 || normalized.length() > 10) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Vehicle number must be XXXXX-XXXX or XXXXXX-XXXX");
    }
    int splitAt = normalized.length() - 4;
    if (splitAt < 5 || splitAt > 6) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Vehicle number must be XXXXX-XXXX or XXXXXX-XXXX");
    }
    return normalized.substring(0, splitAt) + "-" + normalized.substring(splitAt);
  }

  private void syncMasters(ConfirmedLoad l) {
    if (l.getParty() != null && !l.getParty().isBlank() && partyRepository.findByNameIgnoreCase(l.getParty()).isEmpty()) {
      partyRepository.save(new Party(l.getParty()));
    }
    if (!l.getOwnerContact().isBlank()
        && !l.getOwnerName().isBlank()
        && ownerRepository.findByContact(l.getOwnerContact()).isEmpty()) {
      ownerRepository.save(new OwnerMaster(l.getOwnerContact(), l.getOwnerName()));
    }
    if (!l.getVehicle().isBlank()
        && !l.getOwnerContact().isBlank()
        && !l.getOwnerName().isBlank()
        && vehicleRepository.findByVehicleNoIgnoreCase(l.getVehicle()).isEmpty()) {
      vehicleRepository.save(new VehicleMaster(l.getVehicle(), l.getOwnerContact(), l.getOwnerName()));
    }
  }

  private static LocalDate parseDay(String date) {
    if (date == null || date.isBlank()) {
      return LocalDate.now();
    }
    return LocalDate.parse(date);
  }

  @Transactional
  public ConfirmedLoadDto initFlag(Long id, FlagInitRequest req) {
    var user = SecurityUtils.currentUser();
    var l = getEager(id);
    if (l.isFlagged()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Already flagged");
    }
    l.setFlagged(true);
    l.setFlagType(req.flagType() != null ? req.flagType().trim() : "Payment");
    if (req.initialRemark() != null && !req.initialRemark().isBlank()) {
      new FlagComment(l, user, req.initialRemark().trim(), Instant.now());
    }
    loadRepository.save(l);
    return mapper.toDto(getEager(id));
  }

  @Transactional
  public ConfirmedLoadDto removeFlag(Long id) {
    var l = getEager(id);
    l.setFlagged(false);
    l.setFlagType(null);
    l.getFlagComments().clear();
    loadRepository.save(l);
    return mapper.toDto(getEager(id));
  }

  @Transactional
  public ConfirmedLoadDto updateFlagType(Long id, FlagTypeUpdateRequest req) {
    var user = SecurityUtils.currentUser();
    var l = getEager(id);
    if (!l.isFlagged()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Not flagged");
    }
    var old = l.getFlagType();
    var neu = req.flagType() != null ? req.flagType().trim() : "Other";
    if (old != null && old.equals(neu)) {
      return mapper.toDto(l);
    }
    l.setFlagType(neu);
    var msg = "Changed issue type from \"" + (old != null ? old : "") + "\" to \"" + neu + "\"";
    l.getFlagComments().add(new FlagComment(l, user, msg, Instant.now()));
    loadRepository.save(l);
    return mapper.toDto(getEager(id));
  }

  @Transactional
  public ConfirmedLoadDto addFlagComment(Long id, CommentPostRequest req) {
    var user = SecurityUtils.currentUser();
    var l = getEager(id);
    if (!l.isFlagged()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Not flagged");
    }
    if (req.text() == null || req.text().isBlank()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Empty comment");
    }
    l.getFlagComments().add(new FlagComment(l, user, req.text().trim(), Instant.now()));
    loadRepository.save(l);
    return mapper.toDto(getEager(id));
  }
}
