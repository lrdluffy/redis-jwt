package com.strawhats.redisjwt.repository;

import com.strawhats.redisjwt.model.ERole;
import com.strawhats.redisjwt.model.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RoleRepository extends JpaRepository<Role,Long> {
    Optional<Role> findRoleByName(ERole name);
}
