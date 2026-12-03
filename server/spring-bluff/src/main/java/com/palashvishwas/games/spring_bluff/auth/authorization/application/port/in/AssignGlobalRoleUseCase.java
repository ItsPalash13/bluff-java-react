package com.palashvishwas.games.spring_bluff.auth.authorization.application.port.in;

public interface AssignGlobalRoleUseCase {

	void assign(Long userId, String roleCode);
}
