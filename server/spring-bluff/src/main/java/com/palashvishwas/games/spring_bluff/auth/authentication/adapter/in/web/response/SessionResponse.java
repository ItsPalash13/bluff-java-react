package com.palashvishwas.games.spring_bluff.auth.authentication.adapter.in.web.response;

public class SessionResponse {

	private Long id;
	private String name;
	private String email;

	public SessionResponse() {
	}

	public SessionResponse(Long id, String name, String email) {
		this.id = id;
		this.name = name;
		this.email = email;
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public String getEmail() {
		return email;
	}
}
