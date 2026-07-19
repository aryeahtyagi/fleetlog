package com.anand.fleetlog.service;

import com.anand.fleetlog.domain.OwnerMaster;
import com.anand.fleetlog.domain.Party;
import com.anand.fleetlog.domain.VehicleMaster;
import com.anand.fleetlog.repo.OwnerMasterRepository;
import com.anand.fleetlog.repo.PartyRepository;
import com.anand.fleetlog.repo.VehicleMasterRepository;
import com.anand.fleetlog.security.SecurityUtils;
import com.anand.fleetlog.web.dto.OwnerRowDto;
import com.anand.fleetlog.web.dto.PartyRowDto;
import com.anand.fleetlog.web.dto.VehicleRowDto;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class MasterDataService {

  private final PartyRepository partyRepository;
  private final VehicleMasterRepository vehicleRepository;
  private final OwnerMasterRepository ownerRepository;

  public MasterDataService(
      PartyRepository partyRepository,
      VehicleMasterRepository vehicleRepository,
      OwnerMasterRepository ownerRepository) {
    this.partyRepository = partyRepository;
    this.vehicleRepository = vehicleRepository;
    this.ownerRepository = ownerRepository;
  }

  @Transactional(readOnly = true)
  public List<PartyRowDto> listParties() {
    return partyRepository.findAll().stream()
        .sorted((a, b) -> a.getName().compareToIgnoreCase(b.getName()))
        .map(p -> new PartyRowDto(p.getId(), p.getName()))
        .toList();
  }

  @Transactional(readOnly = true)
  public List<VehicleRowDto> listVehicles() {
    return vehicleRepository.findAll().stream()
        .map(
            v ->
                new VehicleRowDto(
                    v.getId(), v.getVehicleNo(), v.getOwnerContact(), v.getOwnerName()))
        .toList();
  }

  @Transactional(readOnly = true)
  public List<OwnerRowDto> listOwners() {
    return ownerRepository.findAll().stream()
        .map(o -> new OwnerRowDto(o.getId(), o.getContact(), o.getName()))
        .toList();
  }

  @Transactional
  public PartyRowDto addParty(String name) {
    SecurityUtils.requireAdmin(SecurityUtils.currentUser());
    var n = name != null ? name.trim() : "";
    if (n.isEmpty()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name required");
    }
    if (partyRepository.findByNameIgnoreCase(n).isPresent()) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Already exists");
    }
    var p = new Party(n);
    partyRepository.save(p);
    return new PartyRowDto(p.getId(), p.getName());
  }

  @Transactional
  public void deleteParty(long id) {
    SecurityUtils.requireAdmin(SecurityUtils.currentUser());
    if (!partyRepository.existsById(id)) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
    partyRepository.deleteById(id);
  }

  @Transactional
  public VehicleRowDto addVehicle(String no, String ownerContact, String ownerName) {
    SecurityUtils.requireAdmin(SecurityUtils.currentUser());
    var vehicleNo = normalizeVehicleNo(no);
    var con = ownerContact != null ? ownerContact.replaceAll("\\D", "") : "";
    var own = ownerName != null ? ownerName.trim() : "";
    if (vehicleNo.isEmpty() || con.length() != 10 || own.isEmpty()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid vehicle row");
    }
    if (vehicleRepository.findByVehicleNoIgnoreCase(vehicleNo).isPresent()) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Vehicle exists");
    }
    var v = new VehicleMaster(vehicleNo, con, own);
    vehicleRepository.save(v);
    if (ownerRepository.findByContact(con).isEmpty()) {
      ownerRepository.save(new OwnerMaster(con, own));
    }
    return new VehicleRowDto(v.getId(), v.getVehicleNo(), v.getOwnerContact(), v.getOwnerName());
  }

  private static String normalizeVehicleNo(String raw) {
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

  @Transactional
  public void deleteVehicle(long id) {
    SecurityUtils.requireAdmin(SecurityUtils.currentUser());
    if (!vehicleRepository.existsById(id)) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
    vehicleRepository.deleteById(id);
  }

  @Transactional
  public OwnerRowDto addOwner(String contact, String name) {
    SecurityUtils.requireAdmin(SecurityUtils.currentUser());
    var con = contact != null ? contact.replaceAll("\\D", "") : "";
    var nm = name != null ? name.trim() : "";
    if (con.length() != 10 || nm.isEmpty()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid owner");
    }
    if (ownerRepository.findByContact(con).isPresent()) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Contact exists");
    }
    var o = new OwnerMaster(con, nm);
    ownerRepository.save(o);
    return new OwnerRowDto(o.getId(), o.getContact(), o.getName());
  }

  @Transactional
  public void deleteOwner(long id) {
    SecurityUtils.requireAdmin(SecurityUtils.currentUser());
    if (!ownerRepository.existsById(id)) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
    ownerRepository.deleteById(id);
  }

  @Transactional
  public PartyRowDto addPartyWithId(long id, String name) {
    SecurityUtils.requireAdmin(SecurityUtils.currentUser());
    var n = name != null ? name.trim() : "";
    if (n.isEmpty()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name required");
    }
    partyRepository.insertWithId(id, n);
    return new PartyRowDto(id, n);
  }

  @Transactional
  public void resetPartySequence() {
    SecurityUtils.requireAdmin(SecurityUtils.currentUser());
    partyRepository.resetSequence();
  }

  @Transactional
  public void clearAllParties() {
    SecurityUtils.requireAdmin(SecurityUtils.currentUser());
    partyRepository.deleteAll();
  }

  @Transactional
  public void clearAllVehicles() {
    SecurityUtils.requireAdmin(SecurityUtils.currentUser());
    vehicleRepository.deleteAll();
  }

  @Transactional
  public void clearAllOwners() {
    SecurityUtils.requireAdmin(SecurityUtils.currentUser());
    ownerRepository.deleteAll();
  }
}
