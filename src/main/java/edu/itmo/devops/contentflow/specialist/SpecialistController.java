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

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * @author Juergen Hoeller
 * @author Mark Fisher
 * @author Ken Krebs
 * @author Arjen Poutsma
 */
@Controller
class SpecialistController {

	private final SpecialistRepository specialistRepository;

	public SpecialistController(SpecialistRepository specialistRepository) {
		this.specialistRepository = specialistRepository;
	}

	@GetMapping("/specialists.html")
	public String showSpecialistList(@RequestParam(defaultValue = "1") int page, Model model) {
		Page<Specialist> paginated = findPaginated(page);
		return addPaginationModel(page, paginated, model);
	}

	private String addPaginationModel(int page, Page<Specialist> paginated, Model model) {
		List<Specialist> listSpecialists = paginated.getContent();
		model.addAttribute("currentPage", page);
		model.addAttribute("totalPages", paginated.getTotalPages());
		model.addAttribute("totalItems", paginated.getTotalElements());
		model.addAttribute("listSpecialists", listSpecialists);
		return "specialists/specialistList";
	}

	private Page<Specialist> findPaginated(int page) {
		int pageSize = 5;
		Pageable pageable = PageRequest.of(page - 1, pageSize);
		return specialistRepository.findAll(pageable);
	}

	@GetMapping({ "/specialists" })
	public @ResponseBody Specialists showResourcesSpecialistList() {
		// Here we are returning an object of type 'Specialists' rather than a collection of Specialist
		// objects so it is simpler for JSon/Object mapping
		Specialists specialists = new Specialists();
		specialists.getSpecialistList().addAll(this.specialistRepository.findAll());
		return specialists;
	}

}
