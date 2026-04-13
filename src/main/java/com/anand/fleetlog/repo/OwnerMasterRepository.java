package com.anand.fleetlog.repo;

import com.anand.fleetlog.domain.OwnerMaster;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OwnerMasterRepository extends JpaRepository<OwnerMaster, Long> {
  Optional<OwnerMaster> findByContact(String contact);
}
