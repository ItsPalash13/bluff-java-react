package com.palashvishwas.games.spring_bluff.auth.authorization.application.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.palashvishwas.games.spring_bluff.auth.authorization.application.port.in.AssignGlobalRoleUseCase;
import com.palashvishwas.games.spring_bluff.auth.authorization.application.port.out.RoleCatalog;
import com.palashvishwas.games.spring_bluff.platform.exception.NotFoundException;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

@Service
public class AssignGlobalRoleService implements AssignGlobalRoleUseCase {

	private final RoleCatalog roleCatalog;

	public AssignGlobalRoleService(RoleCatalog roleCatalog) {
		this.roleCatalog = roleCatalog;
	}

	@Override
	@Transactional
	public void assign(Long userId, String roleCode) {
		if (userId == null) {
			throw new ValidationException("User id is required");
		}
		if (roleCode == null || roleCode.isBlank()) {
			throw new ValidationException("Role code is required");
		}
		if (roleCatalog.userHasGlobalRole(userId, roleCode)) {
			return;
		}
		Long roleId = roleCatalog.findRoleIdByCode(roleCode)
				.orElseThrow(() -> new NotFoundException("Unknown role: " + roleCode));
		roleCatalog.assignGlobalRole(userId, roleId);
	}
}
