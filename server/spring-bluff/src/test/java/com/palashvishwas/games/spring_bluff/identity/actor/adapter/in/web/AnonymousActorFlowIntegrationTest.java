package com.palashvishwas.games.spring_bluff.identity.actor.adapter.in.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "bluff.identity.mode=ANONYMOUS")
class AnonymousActorFlowIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void anonymousVisitorCanCreateAndJoinWithoutSignup() throws Exception {
		MockHttpSession hostSession = new MockHttpSession();

		mockMvc.perform(get("/api/actor/me").session(hostSession))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.type").value("ANONYMOUS"))
				.andExpect(jsonPath("$.id").isString());

		MvcResult createResult = mockMvc.perform(post("/api/rooms").session(hostSession))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.admin").value(true))
				.andExpect(jsonPath("$.code").isString())
				.andReturn();

		String roomCode = JsonPath.read(createResult.getResponse().getContentAsString(), "$.code");

		MockHttpSession guestSession = new MockHttpSession();
		mockMvc.perform(post("/api/rooms/" + roomCode + "/join").session(guestSession))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.code").value(roomCode))
				.andExpect(jsonPath("$.admin").value(false));

		mockMvc.perform(post("/api/auth/signup")
				.session(guestSession)
				.contentType("application/json")
				.content("{\"name\":\"Nope\",\"email\":\"nope@example.com\",\"password\":\"secret\"}"))
				.andExpect(status().isUnauthorized());
	}
}
