package com.palashvishwas.games.spring_bluff.auth.authorization.adapter.out.persistence;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataRoleRepository extends JpaRepository<RoleJpaEntity, Long> {

	Optional<RoleJpaEntity> findByCode(String code);

	boolean existsByCode(String code);
}
