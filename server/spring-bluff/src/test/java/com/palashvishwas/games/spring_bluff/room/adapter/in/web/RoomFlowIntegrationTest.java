package com.palashvishwas.games.spring_bluff.room.adapter.in.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
class RoomFlowIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void signupCreateJoinLockLeave() throws Exception {
		signup("Host", "host@example.com", "secret");
		MockHttpSession hostSession = login("host@example.com", "secret");

		MvcResult createResult = mockMvc.perform(post("/api/rooms").session(hostSession))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.locked").value(false))
				.andExpect(jsonPath("$.code").isString())
				.andExpect(jsonPath("$.admin").value(true))
				.andExpect(jsonPath("$.id").doesNotExist())
				.andReturn();

		String roomCode = JsonPath.read(createResult.getResponse().getContentAsString(), "$.code");

		signup("Guest", "guest@example.com", "secret");
		MockHttpSession guestSession = login("guest@example.com", "secret");

		mockMvc.perform(post("/api/rooms/" + roomCode + "/join").session(guestSession))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.code").value(roomCode))
				.andExpect(jsonPath("$.admin").value(false))
				.andExpect(jsonPath("$.id").doesNotExist());

		mockMvc.perform(post("/api/rooms/" + roomCode + "/lock").session(hostSession))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.locked").value(true));

		signup("Late", "late@example.com", "secret");
		MockHttpSession lateSession = login("late@example.com", "secret");
		mockMvc.perform(post("/api/rooms/" + roomCode + "/join").session(lateSession))
				.andExpect(status().isConflict());

		mockMvc.perform(post("/api/rooms/" + roomCode + "/unlock").session(hostSession))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.locked").value(false));

		mockMvc.perform(post("/api/rooms/" + roomCode + "/leave").session(guestSession))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/api/rooms").session(hostSession))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].code").value(roomCode))
				.andExpect(jsonPath("$[0].admin").value(true))
				.andExpect(jsonPath("$[0].id").doesNotExist());
	}

	@Test
	void deleteRoomRequiresSuperAdmin() throws Exception {
		signup("Owner", "owner@example.com", "secret");
		MockHttpSession ownerSession = login("owner@example.com", "secret");

		MvcResult createResult = mockMvc.perform(post("/api/rooms").session(ownerSession))
				.andExpect(status().isCreated())
				.andReturn();
		String roomCode = JsonPath.read(createResult.getResponse().getContentAsString(), "$.code");

		mockMvc.perform(delete("/api/rooms/" + roomCode).session(ownerSession))
				.andExpect(status().isForbidden());
	}

	private void signup(String name, String email, String password) throws Exception {
		mockMvc.perform(post("/api/auth/signup")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"" + name + "\",\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
				.andExpect(status().isCreated());
	}

	private MockHttpSession login(String email, String password) throws Exception {
		MockHttpSession session = new MockHttpSession();
		mockMvc.perform(post("/api/auth/login")
				.session(session)
				.param("username", email)
				.param("password", password))
				.andExpect(status().isOk());
		return session;
	}
}
