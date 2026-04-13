package com.anand.fleetlog.web;

import com.anand.fleetlog.service.VehicleEnquiryService;
import com.anand.fleetlog.web.dto.ConfirmedLoadDto;
import com.anand.fleetlog.web.dto.ConvertRequest;
import com.anand.fleetlog.web.dto.EnquiryWriteRequest;
import com.anand.fleetlog.web.dto.VehicleEnquiryDto;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/enquiries")
public class VehicleEnquiryController {

  private final VehicleEnquiryService enquiryService;

  public VehicleEnquiryController(VehicleEnquiryService enquiryService) {
    this.enquiryService = enquiryService;
  }

  @GetMapping
  public List<VehicleEnquiryDto> list() {
    return enquiryService.listAll();
  }

  @PostMapping
  public VehicleEnquiryDto create(@RequestBody EnquiryWriteRequest req) {
    return enquiryService.create(req);
  }

  @DeleteMapping("/{id}")
  public void delete(@PathVariable long id) {
    enquiryService.delete(id);
  }

  @PostMapping("/{id}/convert")
  public ConfirmedLoadDto convert(@PathVariable long id, @RequestBody ConvertRequest req) {
    return enquiryService.convert(id, req);
  }
}
