package com.anand.fleetlog.service;

import com.anand.fleetlog.domain.AppUser;
import com.anand.fleetlog.domain.ConfirmedLoad;
import com.anand.fleetlog.domain.OwnerMaster;
import com.anand.fleetlog.domain.Party;
import com.anand.fleetlog.domain.VehicleMaster;
import com.anand.fleetlog.domain.VehicleEnquiry;
import com.anand.fleetlog.repo.ConfirmedLoadRepository;
import com.anand.fleetlog.repo.OwnerMasterRepository;
import com.anand.fleetlog.repo.PartyRepository;
import com.anand.fleetlog.repo.VehicleMasterRepository;
import com.anand.fleetlog.repo.VehicleEnquiryRepository;
import com.anand.fleetlog.security.SecurityUtils;
import com.anand.fleetlog.web.ApiMapper;
import com.anand.fleetlog.web.dto.ConfirmedLoadDto;
import com.anand.fleetlog.web.dto.ConvertRequest;
import com.anand.fleetlog.web.dto.EnquiryWriteRequest;
import com.anand.fleetlog.web.dto.VehicleEnquiryDto;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
public class VehicleEnquiryService {

  private final VehicleEnquiryRepository enquiryRepository;
  private final ConfirmedLoadRepository loadRepository;
  private final PartyRepository partyRepository;
  private final VehicleMasterRepository vehicleRepository;
  private final OwnerMasterRepository ownerRepository;
  private final ApiMapper mapper;

  public VehicleEnquiryService(
      VehicleEnquiryRepository enquiryRepository,
      ConfirmedLoadRepository loadRepository,
      PartyRepository partyRepository,
      VehicleMasterRepository vehicleRepository,
      OwnerMasterRepository ownerRepository,
      ApiMapper mapper) {
    this.enquiryRepository = enquiryRepository;
    this.loadRepository = loadRepository;
    this.partyRepository = partyRepository;
    this.vehicleRepository = vehicleRepository;
    this.ownerRepository = ownerRepository;
    this.mapper = mapper;
  }

  @Transactional(readOnly = true)
  public List<VehicleEnquiryDto> listAll() {
    return enquiryRepository.findAllByOrderByEnquiryDateDescIdDesc().stream()
        .map(mapper::toDto)
        .toList();
  }

  @Transactional
  public VehicleEnquiryDto create(EnquiryWriteRequest req) {
    AppUser user = SecurityUtils.currentUser();
    if (req.vehicle() == null || req.vehicle().isBlank()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vehicle required");
    }
    var q = new VehicleEnquiry();
    q.setEnquiryDate(parseDay(req.date()));
    q.setVehicle(normalizeVehicle(req.vehicle()));
    q.setTonnage(trim(req.tonnage()));
    q.setDriverContact(trim(req.driverContact()));
    q.setLocation(trim(req.location()));
    q.setDestination(trim(req.destination()));
    q.setRecordedBy(user);
    q.setStatus("open");
    q.setCreatedAt(Instant.now());
    enquiryRepository.save(q);
    return mapper.toDto(q);
  }

  @Transactional
  public void delete(Long id) {
    SecurityUtils.requireAdmin(SecurityUtils.currentUser());
    if (!enquiryRepository.existsById(id)) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
    enquiryRepository.deleteById(id);
  }

  @Transactional
  public ConfirmedLoadDto convert(long queryId, ConvertRequest req) {
    AppUser user = SecurityUtils.currentUser();
    var q =
        enquiryRepository
            .findById(queryId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    var l = new ConfirmedLoad();
    l.setLoadDate(q.getEnquiryDate() != null ? q.getEnquiryDate() : LocalDate.now());
    l.setVehicle(q.getVehicle());
    l.setTonnage(trim(q.getTonnage()));
    l.setFromPlace(trim(req.fromPlace()));
    l.setToPlace(trim(q.getDestination()));
    l.setRate(trim(req.rate()));
    l.setRateType("pmt");
    l.setMargin(trim(req.margin()));
    l.setParty(trim(req.party()));
    l.setAdvance(trim(req.advance()));
    l.setBalance(
        req.balance() != null && !req.balance().isBlank() ? req.balance().trim() : "—");
    l.setCommission(trim(req.commission()));
    l.setDriverContact(trim(q.getDriverContact()));
    l.setDriverName(trim(req.driverName()));
    l.setOwnerContact(trim(req.ownerContact()));
    l.setOwnerName(trim(req.ownerName()));
    l.setRecordedBy(user);
    l.setCreatedAt(Instant.now());
    syncMasters(l);
    loadRepository.save(l);
    enquiryRepository.delete(q);
    return mapper.toDto(
        loadRepository.findEagerById(l.getId()).orElseThrow());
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
    if (!l.getParty().isBlank() && partyRepository.findByNameIgnoreCase(l.getParty()).isEmpty()) {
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
}
