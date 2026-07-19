package com.anand.fleetlog.repo;

import com.anand.fleetlog.domain.Party;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PartyRepository extends JpaRepository<Party, Long> {
  Optional<Party> findByNameIgnoreCase(String name);

  @Modifying
  @Query(value = "INSERT INTO party (id, name) VALUES (:id, :name) ON CONFLICT DO NOTHING", nativeQuery = true)
  void insertWithId(@Param("id") long id, @Param("name") String name);

  @Query(value = "SELECT setval(pg_get_serial_sequence('party', 'id'), COALESCE((SELECT MAX(id) FROM party), 0))", nativeQuery = true)
  long resetSequence();
}
