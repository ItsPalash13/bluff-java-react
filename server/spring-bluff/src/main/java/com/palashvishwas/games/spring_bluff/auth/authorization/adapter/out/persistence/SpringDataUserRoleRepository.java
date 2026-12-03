package com.palashvishwas.games.spring_bluff.auth.authorization.adapter.out.persistence;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataUserRoleRepository extends JpaRepository<UserRoleJpaEntity, Long> {

	boolean existsByUserIdAndRoleId(Long userId, Long roleId);

	List<UserRoleJpaEntity> findByUserId(Long userId);
}
