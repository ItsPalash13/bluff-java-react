package com.palashvishwas.games.spring_bluff.auth.authorization.adapter.out.persistence;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataRolePermissionRepository extends JpaRepository<RolePermissionJpaEntity, Long> {

	boolean existsByRoleIdAndPermissionId(Long roleId, Long permissionId);

	List<RolePermissionJpaEntity> findByRoleId(Long roleId);
}
