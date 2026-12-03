package com.palashvishwas.games.spring_bluff.identity.actor.adapter.in.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.palashvishwas.games.spring_bluff.identity.actor.application.port.in.CurrentActor;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;

@RestController
@RequestMapping("/api/actor")
public class ActorController {

	private final CurrentActor currentActor;

	public ActorController(CurrentActor currentActor) {
		this.currentActor = currentActor;
	}

	@GetMapping("/me")
	public ActorMeResponse me() {
		Actor actor = currentActor.requireActor();
		return new ActorMeResponse(actor.type().name(), actor.id(), actor.rateLimitKey());
	}

	public record ActorMeResponse(String type, String id, String rateLimitKey) {
	}
}
