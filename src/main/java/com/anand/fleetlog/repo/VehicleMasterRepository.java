package com.anand.fleetlog.repo;

import com.anand.fleetlog.domain.VehicleMaster;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VehicleMasterRepository extends JpaRepository<VehicleMaster, Long> {
  Optional<VehicleMaster> findByVehicleNoIgnoreCase(String vehicleNo);
}
