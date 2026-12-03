package com.palashvishwas.games.spring_bluff.room.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "bluff.room")
public class RoomStoreProperties {

	/**
	 * Where room + membership state lives: {@code memory}, {@code persistence}, or {@code redis}.
	 */
	private RoomStoreMode store = RoomStoreMode.MEMORY;

	public RoomStoreMode getStore() {
		return store;
	}

	public void setStore(RoomStoreMode store) {
		this.store = store == null ? RoomStoreMode.MEMORY : store;
	}

	public boolean isMemory() {
		return store == RoomStoreMode.MEMORY;
	}

	public boolean isPersistence() {
		return store == RoomStoreMode.PERSISTENCE;
	}

	public boolean isRedis() {
		return store == RoomStoreMode.REDIS;
	}
}
