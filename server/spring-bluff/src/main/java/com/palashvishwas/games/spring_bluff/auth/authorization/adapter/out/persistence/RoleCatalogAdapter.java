package com.palashvishwas.games.spring_bluff.auth.authorization.adapter.out.persistence;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Repository;

import com.palashvishwas.games.spring_bluff.auth.authorization.application.port.out.RoleCatalog;

@Repository
public class RoleCatalogAdapter implements RoleCatalog {

	private final SpringDataRoleRepository roleRepository;
	private final SpringDataPermissionRepository permissionRepository;
	private final SpringDataRolePermissionRepository rolePermissionRepository;
	private final SpringDataUserRoleRepository userRoleRepository;

	RoleCatalogAdapter(
			SpringDataRoleRepository roleRepository,
			SpringDataPermissionRepository permissionRepository,
			SpringDataRolePermissionRepository rolePermissionRepository,
			SpringDataUserRoleRepository userRoleRepository) {
		this.roleRepository = roleRepository;
		this.permissionRepository = permissionRepository;
		this.rolePermissionRepository = rolePermissionRepository;
		this.userRoleRepository = userRoleRepository;
	}

	@Override
	public Optional<Long> findRoleIdByCode(String roleCode) {
		return roleRepository.findByCode(roleCode).map(RoleJpaEntity::getId);
	}

	@Override
	public Set<String> permissionCodesForRole(String roleCode) {
		return roleRepository.findByCode(roleCode)
				.map(role -> rolePermissionRepository.findByRoleId(role.getId()).stream()
						.map(RolePermissionJpaEntity::getPermissionId)
						.map(permissionRepository::findById)
						.flatMap(Optional::stream)
						.map(PermissionJpaEntity::getCode)
						.collect(Collectors.toSet()))
				.orElseGet(Set::of);
	}

	@Override
	public Set<String> globalPermissionCodesForUser(Long userId) {
		Set<String> permissions = new HashSet<>();
		for (UserRoleJpaEntity userRole : userRoleRepository.findByUserId(userId)) {
			roleRepository.findById(userRole.getRoleId()).ifPresent(role ->
					permissions.addAll(permissionCodesForRole(role.getCode())));
		}
		return permissions;
	}

	@Override
	public boolean userHasGlobalRole(Long userId, String roleCode) {
		return roleRepository.findByCode(roleCode)
				.map(role -> userRoleRepository.existsByUserIdAndRoleId(userId, role.getId()))
				.orElse(false);
	}

	@Override
	public void assignGlobalRole(Long userId, Long roleId) {
		if (!userRoleRepository.existsByUserIdAndRoleId(userId, roleId)) {
			userRoleRepository.save(new UserRoleJpaEntity(userId, roleId));
		}
	}
}
