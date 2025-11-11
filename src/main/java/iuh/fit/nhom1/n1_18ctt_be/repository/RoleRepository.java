package iuh.fit.nhom1.n1_18ctt_be.repository;

import iuh.fit.nhom1.n1_18ctt_be.models.Role;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.RoleType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByRoleName(RoleType roleName);
}