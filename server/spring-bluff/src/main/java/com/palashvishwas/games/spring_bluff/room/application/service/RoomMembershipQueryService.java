package com.palashvishwas.games.spring_bluff.room.application.service;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.room.application.port.in.RoomMembershipQuery;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomMemberRepository;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMember;

@Service
public class RoomMembershipQueryService implements RoomMembershipQuery {

	private final RoomMemberRepository roomMemberRepository;

	public RoomMembershipQueryService(RoomMemberRepository roomMemberRepository) {
		this.roomMemberRepository = roomMemberRepository;
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<String> roleInRoom(Actor actor, Long roomId) {
		return roomMemberRepository.findByRoomIdAndActor(roomId, actor)
				.map(RoomMember::getRole)
				.map(Enum::name);
	}
}
