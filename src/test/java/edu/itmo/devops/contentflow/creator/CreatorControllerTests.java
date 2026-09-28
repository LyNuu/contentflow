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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledInNativeImage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.aot.DisabledInAotMode;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Test class for {@link CreatorController}
 *
 * @author Colin But
 * @author Wick Dynex
 */
@WebMvcTest(CreatorController.class)
@DisabledInNativeImage
@DisabledInAotMode
class CreatorControllerTests {

	private static final int TEST_CREATOR_ID = 1;

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private CreatorRepository creators;

	private Creator alexey() {
		Creator alexey = new Creator();
		alexey.setId(TEST_CREATOR_ID);
		alexey.setFirstName("Алексей");
		alexey.setLastName("Волков");
		alexey.setAlias("Последний стабильный коммит");
		alexey.setCity("Санкт-Петербург");
		alexey.setContact("@stable_commit");
		Channel channel = new Channel();
		Platform telegram = new Platform();
		telegram.setName("Telegram");
		channel.setPlatform(telegram);
		channel.setName("Деплой в пятницу");
		channel.setLaunchDate(LocalDate.now());
		alexey.addChannel(channel);
		channel.setId(1);
		return alexey;
	}

	private Creator marina() {
		Creator marina = new Creator();
		marina.setId(2);
		marina.setFirstName("Марина");
		marina.setLastName("Соколова");
		marina.setAlias("Кампус после шести");
		marina.setCity("Москва");
		marina.setContact("@campus_after_six");
		return marina;
	}

	@BeforeEach
	void setup() {

		Creator alexey = alexey();
		given(this.creators.findByLastNameStartingWith(eq("Волков"), any(Pageable.class)))
			.willReturn(new PageImpl<>(List.of(alexey)));

		given(this.creators.findById(TEST_CREATOR_ID)).willReturn(Optional.of(alexey));
		Publication publication = new Publication();
		publication.setDate(LocalDate.now());
		alexey.getChannel("Деплой в пятницу").getPublications().add(publication);

	}

	@Test
	void initCreationForm() throws Exception {
		mockMvc.perform(get("/creators/new"))
			.andExpect(status().isOk())
			.andExpect(model().attributeExists("creator"))
			.andExpect(view().name("creators/createOrUpdateCreatorForm"));
	}

	@Test
	void processCreationFormSuccess() throws Exception {
		mockMvc
			.perform(post("/creators/new").param("firstName", "Joe")
				.param("lastName", "Bloggs")
				.param("alias", "123 Caramel Street")
				.param("city", "London")
				.param("contact", "1316761638"))
			.andExpect(status().is3xxRedirection());
	}

	@Test
	void processCreationFormHasErrors() throws Exception {
		mockMvc
			.perform(post("/creators/new").param("firstName", "Joe").param("lastName", "Bloggs").param("city", "London"))
			.andExpect(status().isOk())
			.andExpect(model().attributeHasErrors("creator"))
			.andExpect(model().attributeHasFieldErrors("creator", "alias"))
			.andExpect(model().attributeHasFieldErrors("creator", "contact"))
			.andExpect(view().name("creators/createOrUpdateCreatorForm"));
	}

	@Test
	void initFindForm() throws Exception {
		mockMvc.perform(get("/creators/find"))
			.andExpect(status().isOk())
			.andExpect(model().attributeExists("creator"))
			.andExpect(view().name("creators/findCreators"));
	}

	@Test
	void processFindFormSuccess() throws Exception {
		Page<Creator> tasks = new PageImpl<>(List.of(alexey(), marina()));
		when(this.creators.findByLastNameStartingWith(anyString(), any(Pageable.class))).thenReturn(tasks);
		mockMvc.perform(get("/creators?page=1")).andExpect(status().isOk()).andExpect(view().name("creators/creatorsList"));
	}

	@Test
	void processFindFormByLastName() throws Exception {
		Page<Creator> tasks = new PageImpl<>(List.of(alexey()));
		when(this.creators.findByLastNameStartingWith(eq("Волков"), any(Pageable.class))).thenReturn(tasks);
		mockMvc.perform(get("/creators?page=1").param("lastName", "Волков"))
			.andExpect(status().is3xxRedirection())
			.andExpect(view().name("redirect:/creators/" + TEST_CREATOR_ID));
	}

	@Test
	void processFindFormIgnoresSurroundingWhitespace() throws Exception {
		Page<Creator> tasks = new PageImpl<>(List.of(alexey()));
		when(this.creators.findByLastNameStartingWith(eq("Волков"), any(Pageable.class))).thenReturn(tasks);

		for (String lastName : List.of(" Волков", "Волков ", " Волков ")) {
			mockMvc.perform(get("/creators?page=1").param("lastName", lastName))
				.andExpect(status().is3xxRedirection())
				.andExpect(view().name("redirect:/creators/" + TEST_CREATOR_ID));
		}

		verify(this.creators, times(3)).findByLastNameStartingWith(eq("Волков"), any(Pageable.class));
	}

	@Test
	void processFindFormWithWhitespaceOnlyLastNameReturnsAllCreators() throws Exception {
		Page<Creator> tasks = new PageImpl<>(List.of(alexey(), marina()));
		when(this.creators.findByLastNameStartingWith(eq(""), any(Pageable.class))).thenReturn(tasks);

		mockMvc.perform(get("/creators?page=1").param("lastName", "   "))
			.andExpect(status().isOk())
			.andExpect(view().name("creators/creatorsList"));

		verify(this.creators).findByLastNameStartingWith(eq(""), any(Pageable.class));
	}

	@Test
	void processFindFormNoCreatorsFound() throws Exception {
		Page<Creator> tasks = new PageImpl<>(List.of());
		when(this.creators.findByLastNameStartingWith(eq("Unknown Surname"), any(Pageable.class))).thenReturn(tasks);
		mockMvc.perform(get("/creators?page=1").param("lastName", "Unknown Surname"))
			.andExpect(status().isOk())
			.andExpect(model().attributeHasFieldErrors("creator", "lastName"))
			.andExpect(model().attributeHasFieldErrorCode("creator", "lastName", "notFound"))
			.andExpect(view().name("creators/findCreators"));

	}

	@Test
	void initUpdateCreatorForm() throws Exception {
		mockMvc.perform(get("/creators/{creatorId}/edit", TEST_CREATOR_ID))
			.andExpect(status().isOk())
			.andExpect(model().attributeExists("creator"))
			.andExpect(model().attribute("creator", hasProperty("lastName", is("Волков"))))
			.andExpect(model().attribute("creator", hasProperty("firstName", is("Алексей"))))
			.andExpect(model().attribute("creator", hasProperty("alias", is("Последний стабильный коммит"))))
			.andExpect(model().attribute("creator", hasProperty("city", is("Санкт-Петербург"))))
			.andExpect(model().attribute("creator", hasProperty("contact", is("@stable_commit"))))
			.andExpect(view().name("creators/createOrUpdateCreatorForm"));
	}

	@Test
	void processUpdateCreatorFormSuccess() throws Exception {
		mockMvc
			.perform(post("/creators/{creatorId}/edit", TEST_CREATOR_ID).param("firstName", "Joe")
				.param("lastName", "Bloggs")
				.param("alias", "123 Caramel Street")
				.param("city", "London")
				.param("contact", "1616291589"))
			.andExpect(status().is3xxRedirection())
			.andExpect(view().name("redirect:/creators/{creatorId}"));
	}

	@Test
	void processUpdateCreatorFormUnchangedSuccess() throws Exception {
		mockMvc.perform(post("/creators/{creatorId}/edit", TEST_CREATOR_ID))
			.andExpect(status().is3xxRedirection())
			.andExpect(view().name("redirect:/creators/{creatorId}"));
	}

	@Test
	void processUpdateCreatorFormHasErrors() throws Exception {
		mockMvc
			.perform(post("/creators/{creatorId}/edit", TEST_CREATOR_ID).param("firstName", "Joe")
				.param("lastName", "Bloggs")
				.param("alias", "")
				.param("contact", ""))
			.andExpect(status().isOk())
			.andExpect(model().attributeHasErrors("creator"))
			.andExpect(model().attributeHasFieldErrors("creator", "alias"))
			.andExpect(model().attributeHasFieldErrors("creator", "contact"))
			.andExpect(view().name("creators/createOrUpdateCreatorForm"));
	}

	@Test
	void showCreator() throws Exception {
		mockMvc.perform(get("/creators/{creatorId}", TEST_CREATOR_ID))
			.andExpect(status().isOk())
			.andExpect(model().attribute("creator", hasProperty("lastName", is("Волков"))))
			.andExpect(model().attribute("creator", hasProperty("firstName", is("Алексей"))))
			.andExpect(model().attribute("creator", hasProperty("alias", is("Последний стабильный коммит"))))
			.andExpect(model().attribute("creator", hasProperty("city", is("Санкт-Петербург"))))
			.andExpect(model().attribute("creator", hasProperty("contact", is("@stable_commit"))))
			.andExpect(model().attribute("creator", hasProperty("channels", not(empty()))))
			.andExpect(model().attribute("creator",
					hasProperty("channels", hasItem(hasProperty("publications", hasSize(greaterThan(0)))))))
			.andExpect(view().name("creators/creatorDetails"));
	}

	@Test
	void processUpdateCreatorFormWithIdMismatch() throws Exception {
		int pathCreatorId = 1;

		Creator creator = new Creator();
		creator.setId(2);
		creator.setFirstName("John");
		creator.setLastName("Doe");
		creator.setAlias("Center Street");
		creator.setCity("New York");
		creator.setContact("0123456789");

		when(creators.findById(pathCreatorId)).thenReturn(Optional.of(creator));

		mockMvc.perform(MockMvcRequestBuilders.post("/creators/{creatorId}/edit", pathCreatorId).flashAttr("creator", creator))
			.andExpect(status().is3xxRedirection())
			.andExpect(redirectedUrl("/creators/" + pathCreatorId + "/edit"))
			.andExpect(flash().attributeExists("error"));
	}

}
