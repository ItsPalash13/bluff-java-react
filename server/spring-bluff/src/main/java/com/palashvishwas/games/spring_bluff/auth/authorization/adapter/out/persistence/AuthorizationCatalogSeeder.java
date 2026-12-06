package com.palashvishwas.games.spring_bluff.auth.authorization.adapter.out.persistence;

import java.util.List;
import java.util.Map;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.palashvishwas.games.spring_bluff.auth.authorization.domain.PermissionCodes;
import com.palashvishwas.games.spring_bluff.auth.authorization.domain.RoleCodes;
import com.palashvishwas.games.spring_bluff.auth.authorization.domain.RoleScope;

/**
 * Boots the RBAC catalog (permissions, roles, grants) into the DB on startup.
 * Source of truth for which role codes imply which {@link PermissionCodes}.
 */
@Component
public class AuthorizationCatalogSeeder implements ApplicationRunner {

	private final SpringDataRoleRepository roleRepository;
	private final SpringDataPermissionRepository permissionRepository;
	private final SpringDataRolePermissionRepository rolePermissionRepository;

	AuthorizationCatalogSeeder(
			SpringDataRoleRepository roleRepository,
			SpringDataPermissionRepository permissionRepository,
			SpringDataRolePermissionRepository rolePermissionRepository) {
		this.roleRepository = roleRepository;
		this.permissionRepository = permissionRepository;
		this.rolePermissionRepository = rolePermissionRepository;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		seedPermissions();
		seedRoles();
		seedGrants();
	}

	private void seedPermissions() {
		for (String code : List.of(
				PermissionCodes.CREATE_ROOM,
				PermissionCodes.JOIN_ROOM,
				PermissionCodes.JOIN_ROOM_AS_SPECTATOR,
				PermissionCodes.LEAVE_ROOM,
				PermissionCodes.REMOVE_PLAYER,
				PermissionCodes.LOCK_ROOM,
				PermissionCodes.UNLOCK_ROOM,
				PermissionCodes.START_GAME,
				PermissionCodes.VIEW_ALL_ROOMS,
				PermissionCodes.DELETE_ROOMS,
				PermissionCodes.ADD_USER,
				PermissionCodes.EDIT_USER,
				PermissionCodes.DELETE_USERS)) {
			if (!permissionRepository.existsByCode(code)) {
				permissionRepository.save(new PermissionJpaEntity(code));
			}
		}
	}

	private void seedRoles() {
		ensureRole(RoleCodes.USER, RoleScope.GLOBAL);
		ensureRole(RoleCodes.ANONYMOUS, RoleScope.GLOBAL);
		ensureRole(RoleCodes.SUPER_ADMIN, RoleScope.GLOBAL);
		ensureRole(RoleCodes.PLAYER, RoleScope.ROOM);
		ensureRole(RoleCodes.SPECTATOR, RoleScope.ROOM);
		ensureRole(RoleCodes.ROOM_ADMIN, RoleScope.ROOM);
	}

	private void ensureRole(String code, RoleScope scope) {
		if (!roleRepository.existsByCode(code)) {
			roleRepository.save(new RoleJpaEntity(code, scope));
		}
	}

	private void seedGrants() {
		List<String> visitorRoomAccess = List.of(
				PermissionCodes.CREATE_ROOM,
				PermissionCodes.JOIN_ROOM,
				PermissionCodes.JOIN_ROOM_AS_SPECTATOR);
		Map<String, List<String>> grants = Map.of(
				RoleCodes.USER, visitorRoomAccess,
				RoleCodes.ANONYMOUS, visitorRoomAccess,
				RoleCodes.PLAYER, List.of(PermissionCodes.LEAVE_ROOM),
				RoleCodes.SPECTATOR, List.of(PermissionCodes.LEAVE_ROOM),
				RoleCodes.ROOM_ADMIN, List.of(
						PermissionCodes.LEAVE_ROOM,
						PermissionCodes.REMOVE_PLAYER,
						PermissionCodes.LOCK_ROOM,
						PermissionCodes.UNLOCK_ROOM,
						PermissionCodes.START_GAME),
				RoleCodes.SUPER_ADMIN, List.of(
						PermissionCodes.CREATE_ROOM,
						PermissionCodes.JOIN_ROOM,
						PermissionCodes.JOIN_ROOM_AS_SPECTATOR,
						PermissionCodes.LEAVE_ROOM,
						PermissionCodes.REMOVE_PLAYER,
						PermissionCodes.LOCK_ROOM,
						PermissionCodes.UNLOCK_ROOM,
						PermissionCodes.START_GAME,
						PermissionCodes.VIEW_ALL_ROOMS,
						PermissionCodes.DELETE_ROOMS,
						PermissionCodes.ADD_USER,
						PermissionCodes.EDIT_USER,
						PermissionCodes.DELETE_USERS));

		grants.forEach(this::grantAll);
	}

	private void grantAll(String roleCode, List<String> permissionCodes) {
		RoleJpaEntity role = roleRepository.findByCode(roleCode).orElseThrow();
		for (String permissionCode : permissionCodes) {
			PermissionJpaEntity permission = permissionRepository.findByCode(permissionCode).orElseThrow();
			if (!rolePermissionRepository.existsByRoleIdAndPermissionId(role.getId(), permission.getId())) {
				rolePermissionRepository.save(new RolePermissionJpaEntity(role.getId(), permission.getId()));
			}
		}
	}
}
