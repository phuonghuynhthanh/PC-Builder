package iuh.fit.nhom1.n1_18ctt_be.services;

import iuh.fit.nhom1.n1_18ctt_be.models.Role;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.RoleType;
import java.util.Optional;

public interface RoleService {
    Optional<Role> findByRoleName(RoleType roleType);
    Role saveRole(Role role);
}