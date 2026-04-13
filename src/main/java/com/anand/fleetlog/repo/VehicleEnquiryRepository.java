package com.anand.fleetlog.repo;

import com.anand.fleetlog.domain.VehicleEnquiry;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VehicleEnquiryRepository extends JpaRepository<VehicleEnquiry, Long> {

  @EntityGraph(attributePaths = "recordedBy")
  List<VehicleEnquiry> findAllByOrderByEnquiryDateDescIdDesc();
}
