package com.gustavo.aestheticsapi.repository;

import com.gustavo.aestheticsapi.domain.entity.Branch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

public interface BranchRepository extends JpaRepository<Branch, Long> {

    List<Branch> findByEstablishmentId(Long establishmentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Branch b where b.id = :id")
    Optional<Branch> lockBranch(Long id);

    Optional<Branch> findBySubdomain(String subdomain);

    Optional<Branch> findByEstablishmentIdAndBranchCode(Long establishmentId, String branchCode);

}
