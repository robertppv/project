package com.catalog.write.repository;

import com.catalog.write.domain.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    Optional<UserAccount> findByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    List<UserAccount> findAllByOrderByIdAsc();

    List<UserAccount> findByOrganizationIdOrderByIdAsc(Long organizationId);

    long countByOrganizationId(Long organizationId);

    long countByOrganizationIdAndRole(Long organizationId, UserAccount.Role role);

    List<UserAccount> findByOrganizationIsNull();
}
