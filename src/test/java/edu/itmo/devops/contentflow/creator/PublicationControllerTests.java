/*
 * Copyright 2012-2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package edu.itmo.devops.contentflow.creator;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledInNativeImage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.aot.DisabledInAotMode;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Test class for {@link PublicationController}
 *
 * @author Colin But
 * @author Wick Dynex
 */
@WebMvcTest(PublicationController.class)
@DisabledInNativeImage
@DisabledInAotMode
class PublicationControllerTests {

	private static final int TEST_CREATOR_ID = 1;

	private static final int TEST_CHANNEL_ID = 1;

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private CreatorRepository creators;

	@BeforeEach
	void init() {
		Creator creator = new Creator();
		Channel channel = new Channel();
		creator.addChannel(channel);
		channel.setId(TEST_CHANNEL_ID);
		given(this.creators.findById(TEST_CREATOR_ID)).willReturn(Optional.of(creator));
	}

	@Test
	void initNewPublicationForm() throws Exception {
		mockMvc.perform(get("/creators/{creatorId}/channels/{channelId}/publications/new", TEST_CREATOR_ID, TEST_CHANNEL_ID))
			.andExpect(status().isOk())
			.andExpect(view().name("channels/createOrUpdatePublicationForm"));
	}

	@Test
	void processNewPublicationFormSuccess() throws Exception {
		mockMvc
			.perform(post("/creators/{creatorId}/channels/{channelId}/publications/new", TEST_CREATOR_ID, TEST_CHANNEL_ID)
				.param("name", "Alexey")
				.param("date", LocalDate.now().plusDays(1).toString())
				.param("description", "Publication Description"))
			.andExpect(status().is3xxRedirection())
			.andExpect(view().name("redirect:/creators/{creatorId}"));
	}

	@Test
	void processNewPublicationFormHasErrors() throws Exception {
		mockMvc
			.perform(post("/creators/{creatorId}/channels/{channelId}/publications/new", TEST_CREATOR_ID, TEST_CHANNEL_ID).param("name",
					"Alexey"))
			.andExpect(model().attributeHasErrors("publication"))
			.andExpect(status().isOk())
			.andExpect(view().name("channels/createOrUpdatePublicationForm"));
	}

	@Test
	void processNewPublicationFormHasErrorsWhenPublicationDateIsNotInFuture() throws Exception {
		mockMvc
			.perform(post("/creators/{creatorId}/channels/{channelId}/publications/new", TEST_CREATOR_ID, TEST_CHANNEL_ID)
				.param("name", "Alexey")
				.param("date", LocalDate.now().toString())
				.param("description", "Publication Description"))
			.andExpect(model().attributeHasFieldErrors("publication", "date"))
			.andExpect(model().attributeHasFieldErrorCode("publication", "date", "typeMismatch.publicationDate"))
			.andExpect(status().isOk())
			.andExpect(view().name("channels/createOrUpdatePublicationForm"));
	}

}
