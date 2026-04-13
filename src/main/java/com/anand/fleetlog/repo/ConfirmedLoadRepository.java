package com.anand.fleetlog.repo;

import com.anand.fleetlog.domain.ConfirmedLoad;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ConfirmedLoadRepository extends JpaRepository<ConfirmedLoad, Long> {

  @EntityGraph(attributePaths = {"recordedBy", "editedBy", "flagComments", "flagComments.author"})
  List<ConfirmedLoad> findAllByOrderByLoadDateDescIdDesc();

  @EntityGraph(attributePaths = {"recordedBy", "editedBy", "flagComments", "flagComments.author"})
  Optional<ConfirmedLoad> findEagerById(Long id);
}
