package com.palashvishwas.games.spring_bluff.room.application.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.palashvishwas.games.spring_bluff.authorization.application.port.in.AuthorizationChecker;
import com.palashvishwas.games.spring_bluff.room.application.port.in.RoomPermissionPort;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomMemberRepository;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMember;

/**
 * Room-owned permission gate (application layer).
 * <p>
 * Resolves the actor's membership role for a room, then delegates to
 * {@link AuthorizationChecker}. Keeps room knowledge out of the authorization
 * module and keeps SecurityContext out of use-case services.
 */
@Service
public class RoomPermissionService implements RoomPermissionPort {

	private final AuthorizationChecker authorizationChecker;
	private final RoomMemberRepository roomMemberRepository;

	public RoomPermissionService(
			AuthorizationChecker authorizationChecker,
			RoomMemberRepository roomMemberRepository) {
		this.authorizationChecker = authorizationChecker;
		this.roomMemberRepository = roomMemberRepository;
	}

	@Override
	@Transactional(readOnly = true)
	public boolean hasInRoom(Long userId, Long roomId, String permission) {
		// Contextual: ROOM_ADMIN in room A does not grant the same permission in room B.
		String roomRole = roomMemberRepository.findByRoomIdAndUserId(roomId, userId)
				.map(RoomMember::getRole)
				.map(Enum::name)
				.orElse(null);
		return authorizationChecker.hasPermission(userId, roomRole, permission);
	}

	@Override
	@Transactional(readOnly = true)
	public boolean hasGlobal(Long userId, String permission) {
		// No membership lookup - e.g. CREATE_ROOM / DELETE_ROOMS from global roles.
		return authorizationChecker.hasGlobal(userId, permission);
	}
}
