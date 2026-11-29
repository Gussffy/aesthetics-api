package com.gustavo.aestheticsapi.repository;

import com.gustavo.aestheticsapi.domain.entity.User;
import com.gustavo.aestheticsapi.domain.enums.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    // Metodo para encontrar um usuário pelo email
    Optional<User> findByEmail (String email);

    Optional<User> findByEmailIgnoreCase(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> lockAccount(Long id);

    @Query("select u.id from User u where u.ownerInviteHash = :hash")
    Optional<Long> findInvitedAccountId(String hash);

    @Query("select u.id from User u where u.establishment.id = :establishmentId and u.role = :role order by u.id")
    List<Long> findAccountIds(Long establishmentId, UserRole role);

    // Metodo para verificar se um email já existe no banco de dados
    boolean existsByEmail(String email);

    List<User> findByEstablishmentId (Long establishmentId);

    List<User> findByBranchId (Long branchId);

    List<User> findByEstablishmentIdAndRole (Long establishmentId, UserRole role);
}
