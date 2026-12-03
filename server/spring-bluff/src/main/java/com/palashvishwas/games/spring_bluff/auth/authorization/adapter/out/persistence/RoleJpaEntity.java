package com.palashvishwas.games.spring_bluff.auth.authorization.adapter.out.persistence;

import com.palashvishwas.games.spring_bluff.auth.authorization.domain.RoleScope;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "roles")
public class RoleJpaEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 64)
	private String code;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private RoleScope scope;

	protected RoleJpaEntity() {
	}

	public RoleJpaEntity(String code, RoleScope scope) {
		this.code = code;
		this.scope = scope;
	}

	public Long getId() {
		return id;
	}

	public String getCode() {
		return code;
	}

	public RoleScope getScope() {
		return scope;
	}
}
