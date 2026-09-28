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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledInNativeImage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.test.context.aot.DisabledInAotMode;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Test class for the {@link ChannelController}
 *
 * @author Colin But
 * @author Wick Dynex
 */
@WebMvcTest(value = ChannelController.class,
		includeFilters = @ComponentScan.Filter(value = PlatformFormatter.class, type = FilterType.ASSIGNABLE_TYPE))
@DisabledInNativeImage
@DisabledInAotMode
class ChannelControllerTests {

	private static final int TEST_CREATOR_ID = 1;

	private static final int TEST_CHANNEL_ID = 1;

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private CreatorRepository creators;

	@MockitoBean
	private PlatformRepository platforms;

	@BeforeEach
	void setup() {
		Platform podcast = new Platform();
		podcast.setId(6);
		podcast.setName("Подкаст");
		given(this.platforms.findPlatforms()).willReturn(List.of(podcast));

		Creator creator = new Creator();
		Channel channel = new Channel();
		Channel secondChannel = new Channel();
		creator.addChannel(channel);
		creator.addChannel(secondChannel);
		channel.setId(TEST_CHANNEL_ID);
		secondChannel.setId(TEST_CHANNEL_ID + 1);
		channel.setName("Тестовый канал");
		secondChannel.setName("Второй канал");
		given(this.creators.findById(TEST_CREATOR_ID)).willReturn(Optional.of(creator));
	}

	@Test
	void initCreationForm() throws Exception {
		mockMvc.perform(get("/creators/{creatorId}/channels/new", TEST_CREATOR_ID))
			.andExpect(status().isOk())
			.andExpect(view().name("channels/createOrUpdateChannelForm"))
			.andExpect(model().attributeExists("channel"));
	}

	@Test
	void processCreationFormSuccess() throws Exception {
		mockMvc
			.perform(post("/creators/{creatorId}/channels/new", TEST_CREATOR_ID).param("name", "Новый канал")
				.param("platform", "Подкаст")
				.param("launchDate", "2015-02-12"))
			.andExpect(status().is3xxRedirection())
			.andExpect(view().name("redirect:/creators/{creatorId}"));
	}

	@Nested
	class ProcessCreationFormHasErrors {

		@Test
		void processCreationFormWithBlankName() throws Exception {
			mockMvc
				.perform(post("/creators/{creatorId}/channels/new", TEST_CREATOR_ID).param("name", "\t \n")
					.param("launchDate", "2015-02-12"))
				.andExpect(model().attributeHasNoErrors("creator"))
				.andExpect(model().attributeHasErrors("channel"))
				.andExpect(model().attributeHasFieldErrors("channel", "name"))
				.andExpect(model().attributeHasFieldErrorCode("channel", "name", "required"))
				.andExpect(status().isOk())
				.andExpect(view().name("channels/createOrUpdateChannelForm"));
		}

		@Test
		void processCreationFormWithDuplicateName() throws Exception {
			mockMvc
				.perform(post("/creators/{creatorId}/channels/new", TEST_CREATOR_ID).param("name", "Тестовый канал")
					.param("launchDate", "2015-02-12"))
				.andExpect(model().attributeHasNoErrors("creator"))
				.andExpect(model().attributeHasErrors("channel"))
				.andExpect(model().attributeHasFieldErrors("channel", "name"))
				.andExpect(model().attributeHasFieldErrorCode("channel", "name", "duplicate"))
				.andExpect(status().isOk())
				.andExpect(view().name("channels/createOrUpdateChannelForm"));
		}

		@Test
		void processCreationFormWithMissingPlatform() throws Exception {
			mockMvc
				.perform(post("/creators/{creatorId}/channels/new", TEST_CREATOR_ID).param("name", "Новый канал")
					.param("launchDate", "2015-02-12"))
				.andExpect(model().attributeHasNoErrors("creator"))
				.andExpect(model().attributeHasErrors("channel"))
				.andExpect(model().attributeHasFieldErrors("channel", "platform"))
				.andExpect(model().attributeHasFieldErrorCode("channel", "platform", "required"))
				.andExpect(status().isOk())
				.andExpect(view().name("channels/createOrUpdateChannelForm"));
		}

		@Test
		void processCreationFormWithInvalidLaunchDate() throws Exception {
			LocalDate currentDate = LocalDate.now();
			String futureLaunchDate = currentDate.plusMonths(1).toString();

			mockMvc
				.perform(post("/creators/{creatorId}/channels/new", TEST_CREATOR_ID).param("name", "Новый канал")
					.param("launchDate", futureLaunchDate))
				.andExpect(model().attributeHasNoErrors("creator"))
				.andExpect(model().attributeHasErrors("channel"))
				.andExpect(model().attributeHasFieldErrors("channel", "launchDate"))
				.andExpect(model().attributeHasFieldErrorCode("channel", "launchDate", "typeMismatch.launchDate"))
				.andExpect(status().isOk())
				.andExpect(view().name("channels/createOrUpdateChannelForm"));
		}

		@Test
		void processCreationFormWithDataIntegrityViolation() throws Exception {
			given(creators.saveAndFlush(any(Creator.class)))
				.willThrow(new DataIntegrityViolationException("Duplicate key: unique_creator_channel_name"));
			mockMvc
				.perform(post("/creators/{creatorId}/channels/new", TEST_CREATOR_ID).param("name", "Новый канал")
					.param("platform", "Подкаст")
					.param("launchDate", "2015-02-12"))
				.andExpect(model().attributeHasNoErrors("creator"))
				.andExpect(model().attributeHasErrors("channel"))
				.andExpect(model().attributeHasFieldErrors("channel", "name"))
				.andExpect(model().attributeHasFieldErrorCode("channel", "name", "duplicate"))
				.andExpect(status().isOk())
				.andExpect(view().name("channels/createOrUpdateChannelForm"));
		}

		@Test
		void initUpdateForm() throws Exception {
			mockMvc.perform(get("/creators/{creatorId}/channels/{channelId}/edit", TEST_CREATOR_ID, TEST_CHANNEL_ID))
				.andExpect(status().isOk())
				.andExpect(model().attributeExists("channel"))
				.andExpect(view().name("channels/createOrUpdateChannelForm"));
		}

	}

	@Test
	void processUpdateFormSuccess() throws Exception {
		mockMvc
			.perform(post("/creators/{creatorId}/channels/{channelId}/edit", TEST_CREATOR_ID, TEST_CHANNEL_ID).param("name", "Новый канал")
				.param("platform", "Подкаст")
				.param("launchDate", "2015-02-12"))
			.andExpect(status().is3xxRedirection())
			.andExpect(view().name("redirect:/creators/{creatorId}"));
	}

	@Test
	void processUpdateFormWithSameName() throws Exception {
		mockMvc.perform(post("/creators/{creatorId}/channels/{channelId}/edit", TEST_CREATOR_ID, TEST_CHANNEL_ID).param("name", "Тестовый канал") // same
																														// name
																														// as
																														// existing
																														// channel
			.param("platform", "Подкаст")
			.param("launchDate", "2015-02-12"))
			.andExpect(status().is3xxRedirection())
			.andExpect(view().name("redirect:/creators/{creatorId}"));
	}

	@Nested
	class ProcessUpdateFormHasErrors {

		@Test
		void processUpdateFormWithDuplicateName() throws Exception {
			mockMvc
				.perform(post("/creators/{creatorId}/channels/{channelId}/edit", TEST_CREATOR_ID, TEST_CHANNEL_ID + 1)
					.param("name", "Тестовый канал")
					.param("platform", "Подкаст")
					.param("launchDate", "2015-02-12"))
				.andExpect(model().attributeHasNoErrors("creator"))
				.andExpect(model().attributeHasErrors("channel"))
				.andExpect(model().attributeHasFieldErrors("channel", "name"))
				.andExpect(model().attributeHasFieldErrorCode("channel", "name", "duplicate"))
				.andExpect(status().isOk())
				.andExpect(view().name("channels/createOrUpdateChannelForm"));
		}

		@Test
		void processUpdateFormWithInvalidLaunchDate() throws Exception {
			mockMvc
				.perform(post("/creators/{creatorId}/channels/{channelId}/edit", TEST_CREATOR_ID, TEST_CHANNEL_ID).param("name", " ")
					.param("launchDate", "2015/02/12"))
				.andExpect(model().attributeHasNoErrors("creator"))
				.andExpect(model().attributeHasErrors("channel"))
				.andExpect(model().attributeHasFieldErrors("channel", "launchDate"))
				.andExpect(model().attributeHasFieldErrorCode("channel", "launchDate", "typeMismatch"))
				.andExpect(view().name("channels/createOrUpdateChannelForm"));
		}

		@Test
		void processUpdateFormWithBlankName() throws Exception {
			mockMvc
				.perform(post("/creators/{creatorId}/channels/{channelId}/edit", TEST_CREATOR_ID, TEST_CHANNEL_ID).param("name", "  ")
					.param("launchDate", "2015-02-12"))
				.andExpect(model().attributeHasNoErrors("creator"))
				.andExpect(model().attributeHasErrors("channel"))
				.andExpect(model().attributeHasFieldErrors("channel", "name"))
				.andExpect(model().attributeHasFieldErrorCode("channel", "name", "required"))
				.andExpect(view().name("channels/createOrUpdateChannelForm"));
		}

		@Test
		void processUpdateFormWithDataIntegrityViolation() throws Exception {
			given(creators.saveAndFlush(any(Creator.class)))
				.willThrow(new DataIntegrityViolationException("Duplicate key: unique_creator_channel_name"));
			mockMvc
				.perform(post("/creators/{creatorId}/channels/{channelId}/edit", TEST_CREATOR_ID, TEST_CHANNEL_ID).param("name", "Новый канал")
					.param("platform", "Подкаст")
					.param("launchDate", "2015-02-12"))
				.andExpect(model().attributeHasNoErrors("creator"))
				.andExpect(model().attributeHasErrors("channel"))
				.andExpect(model().attributeHasFieldErrors("channel", "name"))
				.andExpect(model().attributeHasFieldErrorCode("channel", "name", "duplicate"))
				.andExpect(status().isOk())
				.andExpect(view().name("channels/createOrUpdateChannelForm"));
		}

	}

}
