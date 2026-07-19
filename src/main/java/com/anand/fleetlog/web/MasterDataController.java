package com.anand.fleetlog.web;

import com.anand.fleetlog.service.MasterDataService;
import com.anand.fleetlog.web.dto.OwnerRowDto;
import com.anand.fleetlog.web.dto.PartyRowDto;
import com.anand.fleetlog.web.dto.VehicleRowDto;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/master")
public class MasterDataController {

  private final MasterDataService masterDataService;

  public MasterDataController(MasterDataService masterDataService) {
    this.masterDataService = masterDataService;
  }

  @GetMapping("/parties")
  public List<PartyRowDto> parties() {
    return masterDataService.listParties();
  }

  @PostMapping("/parties")
  public PartyRowDto addParty(@RequestBody Map<String, String> body) {
    return masterDataService.addParty(body.get("name"));
  }

  @PostMapping("/parties/with-id")
  public PartyRowDto addPartyWithId(@RequestBody Map<String, Object> body) {
    long id = ((Number) body.get("id")).longValue();
    String name = (String) body.get("name");
    return masterDataService.addPartyWithId(id, name);
  }

  @PostMapping("/parties/resetseq")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void resetPartySequence() {
    masterDataService.resetPartySequence();
  }

  @DeleteMapping("/parties/all")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void clearParties() {
    masterDataService.clearAllParties();
  }

  @DeleteMapping("/parties/{id}")
  public void deleteParty(@PathVariable long id) {
    masterDataService.deleteParty(id);
  }

  @GetMapping("/vehicles")
  public List<VehicleRowDto> vehicles() {
    return masterDataService.listVehicles();
  }

  @PostMapping("/vehicles")
  public VehicleRowDto addVehicle(@RequestBody Map<String, String> body) {
    return masterDataService.addVehicle(
        body.get("no"), body.get("ownerContact"), body.get("ownerName"));
  }

  @DeleteMapping("/vehicles/all")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void clearVehicles() {
    masterDataService.clearAllVehicles();
  }

  @DeleteMapping("/vehicles/{id}")
  public void deleteVehicle(@PathVariable long id) {
    masterDataService.deleteVehicle(id);
  }

  @GetMapping("/owners")
  public List<OwnerRowDto> owners() {
    return masterDataService.listOwners();
  }

  @PostMapping("/owners")
  public OwnerRowDto addOwner(@RequestBody Map<String, String> body) {
    return masterDataService.addOwner(body.get("contact"), body.get("name"));
  }

  @DeleteMapping("/owners/all")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void clearOwners() {
    masterDataService.clearAllOwners();
  }

  @DeleteMapping("/owners/{id}")
  public void deleteOwner(@PathVariable long id) {
    masterDataService.deleteOwner(id);
  }
}
