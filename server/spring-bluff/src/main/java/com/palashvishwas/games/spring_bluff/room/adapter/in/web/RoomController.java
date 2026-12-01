package com.palashvishwas.games.spring_bluff.room.adapter.in.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.palashvishwas.games.spring_bluff.room.adapter.in.web.request.RemovePlayerRequest;
import com.palashvishwas.games.spring_bluff.room.adapter.in.web.response.RoomResponse;
import com.palashvishwas.games.spring_bluff.room.application.command.CreateRoomCommand;
import com.palashvishwas.games.spring_bluff.room.application.command.RemovePlayerCommand;
import com.palashvishwas.games.spring_bluff.room.application.command.RoomActorCommand;
import com.palashvishwas.games.spring_bluff.room.application.port.in.CreateRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.in.DeleteRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.in.JoinRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.in.LeaveRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.in.ListRoomsUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.in.LockRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.in.RemovePlayerUseCase;

/**
 * Room HTTP API. Public identity is room {@code code} (not numeric id).
 * <p>
 * {@code @PreAuthorize} delegates to {@code roomSecurity} (Spring Security edge).
 * Use cases still enforce permissions via {@code RoomPermissionService} so rules
 * hold even if called outside this controller.
 */
@RestController
@RequestMapping("/api/rooms")
public class RoomController {

	private final CreateRoomUseCase createRoomUseCase;
	private final JoinRoomUseCase joinRoomUseCase;
	private final LeaveRoomUseCase leaveRoomUseCase;
	private final LockRoomUseCase lockRoomUseCase;
	private final RemovePlayerUseCase removePlayerUseCase;
	private final DeleteRoomUseCase deleteRoomUseCase;
	private final ListRoomsUseCase listRoomsUseCase;
	private final CurrentUserResolver currentUserResolver;
	private final RoomCodeResolver roomCodeResolver;

	public RoomController(
			CreateRoomUseCase createRoomUseCase,
			JoinRoomUseCase joinRoomUseCase,
			LeaveRoomUseCase leaveRoomUseCase,
			LockRoomUseCase lockRoomUseCase,
			RemovePlayerUseCase removePlayerUseCase,
			DeleteRoomUseCase deleteRoomUseCase,
			ListRoomsUseCase listRoomsUseCase,
			CurrentUserResolver currentUserResolver,
			RoomCodeResolver roomCodeResolver) {
		this.createRoomUseCase = createRoomUseCase;
		this.joinRoomUseCase = joinRoomUseCase;
		this.leaveRoomUseCase = leaveRoomUseCase;
		this.lockRoomUseCase = lockRoomUseCase;
		this.removePlayerUseCase = removePlayerUseCase;
		this.deleteRoomUseCase = deleteRoomUseCase;
		this.listRoomsUseCase = listRoomsUseCase;
		this.currentUserResolver = currentUserResolver;
		this.roomCodeResolver = roomCodeResolver;
	}

	@GetMapping
	@PreAuthorize("@roomSecurity.canListRooms(authentication)")
	public List<RoomResponse> list(Authentication authentication) {
		Long userId = currentUserResolver.requireUserId(authentication);
		return listRoomsUseCase.listFor(userId).stream()
				.map(view -> RoomResponse.from(view, userId))
				.toList();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("@roomSecurity.canCreateRoom(authentication)")
	public RoomResponse create(Authentication authentication) {
		Long userId = currentUserResolver.requireUserId(authentication);
		return RoomResponse.from(createRoomUseCase.create(new CreateRoomCommand(userId)), userId);
	}

	@PostMapping("/{roomCode}/join")
	@PreAuthorize("@roomSecurity.canJoinRoom(authentication, #roomCode)")
	public RoomResponse join(@PathVariable String roomCode, Authentication authentication) {
		Long userId = currentUserResolver.requireUserId(authentication);
		Long roomId = roomCodeResolver.requireRoomId(roomCode);
		return RoomResponse.from(joinRoomUseCase.joinAsPlayer(new RoomActorCommand(roomId, userId)), userId);
	}

	@PostMapping("/{roomCode}/spectate")
	@PreAuthorize("@roomSecurity.canSpectateRoom(authentication, #roomCode)")
	public RoomResponse spectate(@PathVariable String roomCode, Authentication authentication) {
		Long userId = currentUserResolver.requireUserId(authentication);
		Long roomId = roomCodeResolver.requireRoomId(roomCode);
		return RoomResponse.from(joinRoomUseCase.joinAsSpectator(new RoomActorCommand(roomId, userId)), userId);
	}

	@PostMapping("/{roomCode}/leave")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("@roomSecurity.canLeaveRoom(authentication, #roomCode)")
	public void leave(@PathVariable String roomCode, Authentication authentication) {
		Long userId = currentUserResolver.requireUserId(authentication);
		Long roomId = roomCodeResolver.requireRoomId(roomCode);
		leaveRoomUseCase.leave(new RoomActorCommand(roomId, userId));
	}

	@PostMapping("/{roomCode}/lock")
	@PreAuthorize("@roomSecurity.canLockRoom(authentication, #roomCode)")
	public RoomResponse lock(@PathVariable String roomCode, Authentication authentication) {
		Long userId = currentUserResolver.requireUserId(authentication);
		Long roomId = roomCodeResolver.requireRoomId(roomCode);
		return RoomResponse.from(lockRoomUseCase.lock(new RoomActorCommand(roomId, userId)), userId);
	}

	@PostMapping("/{roomCode}/unlock")
	@PreAuthorize("@roomSecurity.canUnlockRoom(authentication, #roomCode)")
	public RoomResponse unlock(@PathVariable String roomCode, Authentication authentication) {
		Long userId = currentUserResolver.requireUserId(authentication);
		Long roomId = roomCodeResolver.requireRoomId(roomCode);
		return RoomResponse.from(lockRoomUseCase.unlock(new RoomActorCommand(roomId, userId)), userId);
	}

	@PostMapping("/{roomCode}/remove-player")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("@roomSecurity.canRemovePlayer(authentication, #roomCode)")
	public void removePlayer(
			@PathVariable String roomCode,
			@RequestBody RemovePlayerRequest request,
			Authentication authentication) {
		Long userId = currentUserResolver.requireUserId(authentication);
		Long roomId = roomCodeResolver.requireRoomId(roomCode);
		removePlayerUseCase.remove(new RemovePlayerCommand(roomId, userId, request.getUserId()));
	}

	@DeleteMapping("/{roomCode}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("@roomSecurity.canDeleteRoom(authentication, #roomCode)")
	public void delete(@PathVariable String roomCode, Authentication authentication) {
		Long userId = currentUserResolver.requireUserId(authentication);
		Long roomId = roomCodeResolver.requireRoomId(roomCode);
		deleteRoomUseCase.delete(new RoomActorCommand(roomId, userId));
	}
}
