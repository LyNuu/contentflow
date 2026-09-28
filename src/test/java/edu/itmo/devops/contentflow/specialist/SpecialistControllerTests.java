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

package edu.itmo.devops.contentflow.specialist;

import org.assertj.core.util.Lists;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledInNativeImage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.aot.DisabledInAotMode;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Test class for the {@link SpecialistController}
 */

@WebMvcTest(SpecialistController.class)
@DisabledInNativeImage
@DisabledInAotMode
class SpecialistControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private SpecialistRepository specialists;

	private Specialist ilya() {
		Specialist ilya = new Specialist();
		ilya.setFirstName("Илья");
		ilya.setLastName("Лебедев");
		ilya.setId(1);
		return ilya;
	}

	private Specialist marina() {
		Specialist marina = new Specialist();
		marina.setFirstName("Марина");
		marina.setLastName("Волкова");
		marina.setId(2);
		Expertise videoProduction = new Expertise();
		videoProduction.setId(1);
		videoProduction.setName("видеомонтаж");
		marina.addExpertise(videoProduction);
		return marina;
	}

	@BeforeEach
	void setup() {
		given(this.specialists.findAll()).willReturn(Lists.newArrayList(ilya(), marina()));
		given(this.specialists.findAll(any(Pageable.class)))
			.willReturn(new PageImpl<Specialist>(Lists.newArrayList(ilya(), marina())));

	}

	@Test
	void showSpecialistListHtml() throws Exception {

		mockMvc.perform(MockMvcRequestBuilders.get("/specialists.html?page=1"))
			.andExpect(status().isOk())
			.andExpect(model().attributeExists("listSpecialists"))
			.andExpect(view().name("specialists/specialistList"));

	}

	@Test
	void showResourcesSpecialistList() throws Exception {
		ResultActions actions = mockMvc.perform(get("/specialists").accept(MediaType.APPLICATION_JSON))
			.andExpect(status().isOk());
		actions.andExpect(content().contentType(MediaType.APPLICATION_JSON))
			.andExpect(jsonPath("$.specialistList[0].id").value(1));
	}

}
