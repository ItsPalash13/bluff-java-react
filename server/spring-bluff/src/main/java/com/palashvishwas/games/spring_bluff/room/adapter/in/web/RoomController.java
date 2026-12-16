package com.palashvishwas.games.spring_bluff.room.adapter.in.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.palashvishwas.games.spring_bluff.identity.actor.application.port.in.CurrentActor;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.ActorType;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;
import com.palashvishwas.games.spring_bluff.room.adapter.in.web.request.DisplayNameRequest;
import com.palashvishwas.games.spring_bluff.room.adapter.in.web.request.RemovePlayerRequest;
import com.palashvishwas.games.spring_bluff.room.adapter.in.web.response.RoomResponse;
import com.palashvishwas.games.spring_bluff.room.application.command.CreateRoomCommand;
import com.palashvishwas.games.spring_bluff.room.application.command.RemovePlayerCommand;
import com.palashvishwas.games.spring_bluff.room.application.command.RoomActorCommand;
import com.palashvishwas.games.spring_bluff.room.application.port.in.CreateRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.in.DeleteRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.in.GetRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.in.JoinRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.in.LeaveRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.in.ListRoomsUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.in.LockRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.in.RemovePlayerUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.in.UpdateRoomProfileUseCase;

/**
 * Room HTTP API. Public identity is room {@code code} (not numeric id).
 * Membership commands stay on HTTP; WebSocket only pushes presence/events.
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
	private final UpdateRoomProfileUseCase updateRoomProfileUseCase;
	private final ListRoomsUseCase listRoomsUseCase;
	private final GetRoomUseCase getRoomUseCase;
	private final CurrentActor currentActor;
	private final RoomCodeResolver roomCodeResolver;

	public RoomController(
			CreateRoomUseCase createRoomUseCase,
			JoinRoomUseCase joinRoomUseCase,
			LeaveRoomUseCase leaveRoomUseCase,
			LockRoomUseCase lockRoomUseCase,
			RemovePlayerUseCase removePlayerUseCase,
			DeleteRoomUseCase deleteRoomUseCase,
			UpdateRoomProfileUseCase updateRoomProfileUseCase,
			ListRoomsUseCase listRoomsUseCase,
			GetRoomUseCase getRoomUseCase,
			CurrentActor currentActor,
			RoomCodeResolver roomCodeResolver) {
		this.createRoomUseCase = createRoomUseCase;
		this.joinRoomUseCase = joinRoomUseCase;
		this.leaveRoomUseCase = leaveRoomUseCase;
		this.lockRoomUseCase = lockRoomUseCase;
		this.removePlayerUseCase = removePlayerUseCase;
		this.deleteRoomUseCase = deleteRoomUseCase;
		this.updateRoomProfileUseCase = updateRoomProfileUseCase;
		this.listRoomsUseCase = listRoomsUseCase;
		this.getRoomUseCase = getRoomUseCase;
		this.currentActor = currentActor;
		this.roomCodeResolver = roomCodeResolver;
	}

	@GetMapping
	@PreAuthorize("@roomSecurity.canListRooms()")
	public List<RoomResponse> list() {
		Actor actor = currentActor.requireActor();
		return listRoomsUseCase.listFor(actor).stream()
				.map(view -> RoomResponse.from(view, actor))
				.toList();
	}

	@GetMapping("/{roomCode}")
	@PreAuthorize("@roomSecurity.canGetRoom(#roomCode)")
	public RoomResponse get(@PathVariable String roomCode) {
		Actor actor = currentActor.requireActor();
		Long roomId = roomCodeResolver.requireRoomId(roomCode);
		return RoomResponse.from(getRoomUseCase.getForMember(roomId, actor), actor);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("@roomSecurity.canCreateRoom()")
	public RoomResponse create(@RequestBody(required = false) DisplayNameRequest request) {
		Actor actor = currentActor.requireActor();
		String displayName = request == null ? null : request.getDisplayName();
		String avatarImageId = request == null ? null : request.getAvatarImageId();
		return RoomResponse.from(
				createRoomUseCase.create(new CreateRoomCommand(actor, displayName, avatarImageId)),
				actor);
	}

	@PostMapping("/{roomCode}/join")
	@PreAuthorize("@roomSecurity.canJoinRoom(#roomCode)")
	public RoomResponse join(
			@PathVariable String roomCode,
			@RequestBody(required = false) DisplayNameRequest request) {
		Actor actor = currentActor.requireActor();
		Long roomId = roomCodeResolver.requireRoomId(roomCode);
		String displayName = request == null ? null : request.getDisplayName();
		String avatarImageId = request == null ? null : request.getAvatarImageId();
		return RoomResponse.from(
				joinRoomUseCase.joinAsPlayer(new RoomActorCommand(roomId, actor, displayName, avatarImageId)),
				actor);
	}

	@PostMapping("/{roomCode}/spectate")
	@PreAuthorize("@roomSecurity.canSpectateRoom(#roomCode)")
	public RoomResponse spectate(
			@PathVariable String roomCode,
			@RequestBody(required = false) DisplayNameRequest request) {
		Actor actor = currentActor.requireActor();
		Long roomId = roomCodeResolver.requireRoomId(roomCode);
		String displayName = request == null ? null : request.getDisplayName();
		String avatarImageId = request == null ? null : request.getAvatarImageId();
		return RoomResponse.from(
				joinRoomUseCase.joinAsSpectator(new RoomActorCommand(roomId, actor, displayName, avatarImageId)),
				actor);
	}

	@PostMapping("/{roomCode}/leave")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("@roomSecurity.canLeaveRoom(#roomCode)")
	public void leave(@PathVariable String roomCode) {
		Actor actor = currentActor.requireActor();
		Long roomId = roomCodeResolver.requireRoomId(roomCode);
		leaveRoomUseCase.leave(new RoomActorCommand(roomId, actor));
	}

	@PostMapping("/{roomCode}/profile")
	@PreAuthorize("@roomSecurity.canUpdateProfile(#roomCode)")
	public RoomResponse updateProfile(
			@PathVariable String roomCode,
			@RequestBody(required = false) DisplayNameRequest request) {
		Actor actor = currentActor.requireActor();
		Long roomId = roomCodeResolver.requireRoomId(roomCode);
		String displayName = request == null ? null : request.getDisplayName();
		String avatarImageId = request == null ? null : request.getAvatarImageId();
		return RoomResponse.from(
				updateRoomProfileUseCase.update(new RoomActorCommand(roomId, actor, displayName, avatarImageId)),
				actor);
	}

	@PostMapping("/{roomCode}/lock")
	@PreAuthorize("@roomSecurity.canLockRoom(#roomCode)")
	public RoomResponse lock(@PathVariable String roomCode) {
		Actor actor = currentActor.requireActor();
		Long roomId = roomCodeResolver.requireRoomId(roomCode);
		return RoomResponse.from(lockRoomUseCase.lock(new RoomActorCommand(roomId, actor)), actor);
	}

	@PostMapping("/{roomCode}/unlock")
	@PreAuthorize("@roomSecurity.canUnlockRoom(#roomCode)")
	public RoomResponse unlock(@PathVariable String roomCode) {
		Actor actor = currentActor.requireActor();
		Long roomId = roomCodeResolver.requireRoomId(roomCode);
		return RoomResponse.from(lockRoomUseCase.unlock(new RoomActorCommand(roomId, actor)), actor);
	}

	@PostMapping("/{roomCode}/remove-player")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("@roomSecurity.canRemovePlayer(#roomCode)")
	public void removePlayer(@PathVariable String roomCode, @RequestBody RemovePlayerRequest request) {
		Actor actor = currentActor.requireActor();
		Long roomId = roomCodeResolver.requireRoomId(roomCode);
		Actor target = parseTarget(request);
		removePlayerUseCase.remove(new RemovePlayerCommand(roomId, actor, target));
	}

	@DeleteMapping("/{roomCode}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("@roomSecurity.canDeleteRoom(#roomCode)")
	public void delete(@PathVariable String roomCode) {
		Actor actor = currentActor.requireActor();
		Long roomId = roomCodeResolver.requireRoomId(roomCode);
		deleteRoomUseCase.delete(new RoomActorCommand(roomId, actor));
	}

	private static Actor parseTarget(RemovePlayerRequest request) {
		if (request.getActorType() == null || request.getActorId() == null || request.getActorId().isBlank()) {
			throw new ValidationException("Target actorType and actorId are required");
		}
		try {
			return Actor.of(ActorType.valueOf(request.getActorType().trim().toUpperCase()), request.getActorId());
		} catch (IllegalArgumentException ex) {
			throw new ValidationException("Invalid target actorType");
		}
	}
}
