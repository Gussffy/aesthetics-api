package com.gustavo.aestheticsapi.repository;

import com.gustavo.aestheticsapi.domain.entity.Establishment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EstablishmentRepository extends JpaRepository<Establishment, Long> {

    Optional<Establishment> findBySlug(String slug);

    boolean existsBySlug(String slug);

    Optional<Establishment> findByOwnerEmail(String ownerEmail);

    boolean existsByOwnerEmail(String ownerEmail);
}
