package com.palashvishwas.games.spring_bluff.auth.authorization.application.port.out;

import java.util.Optional;
import java.util.Set;

/**
 * Read/write access to the seeded role–permission catalog and global user–role links.
 * Does not know Spring Security authorities; permissions are plain string codes.
 */
public interface RoleCatalog {

	Optional<Long> findRoleIdByCode(String roleCode);

	/** Permissions granted by a role code (global or contextual, e.g. ROOM_ADMIN). */
	Set<String> permissionCodesForRole(String roleCode);

	/** Union of permissions from the user's globally assigned roles (e.g. USER, SUPER_ADMIN). */
	Set<String> globalPermissionCodesForUser(Long userId);

	boolean userHasGlobalRole(Long userId, String roleCode);

	void assignGlobalRole(Long userId, Long roleId);
}
