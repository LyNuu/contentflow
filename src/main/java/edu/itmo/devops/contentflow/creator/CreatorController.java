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

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;

import jakarta.validation.Valid;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * @author Juergen Hoeller
 * @author Ken Krebs
 * @author Arjen Poutsma
 * @author Michael Isvy
 * @author Wick Dynex
 */
@Controller
class CreatorController {

	private static final String VIEWS_CREATOR_CREATE_OR_UPDATE_FORM = "creators/createOrUpdateCreatorForm";

	private final CreatorRepository creators;

	public CreatorController(CreatorRepository creators) {
		this.creators = creators;
	}

	@InitBinder
	public void setAllowedFields(WebDataBinder dataBinder) {
		dataBinder.setDisallowedFields("id", "*.id");
	}

	@ModelAttribute("creator")
	public Creator findCreator(@PathVariable(name = "creatorId", required = false) Integer creatorId) {
		return creatorId == null ? new Creator()
				: this.creators.findById(creatorId)
					.orElseThrow(() -> new IllegalArgumentException("Creator not found with id: " + creatorId
							+ ". Please ensure the ID is correct " + "and the creator exists in the database."));
	}

	@GetMapping("/creators/new")
	public String initCreationForm() {
		return VIEWS_CREATOR_CREATE_OR_UPDATE_FORM;
	}

	@PostMapping("/creators/new")
	public String processCreationForm(@Valid Creator creator, BindingResult result, RedirectAttributes redirectAttributes) {
		if (result.hasErrors()) {
			redirectAttributes.addFlashAttribute("error", "There was an error in creating the creator.");
			return VIEWS_CREATOR_CREATE_OR_UPDATE_FORM;
		}

		this.creators.save(creator);
		redirectAttributes.addFlashAttribute("message", "New Creator Created");
		return "redirect:/creators/" + creator.getId();
	}

	@GetMapping("/creators/find")
	public String initFindForm() {
		return "creators/findCreators";
	}

	@GetMapping("/creators")
	public String processFindForm(@RequestParam(defaultValue = "1") int page, Creator creator, BindingResult result,
			Model model) {
		// allow parameterless GET request for /creators to return all records
		String lastName = creator.getLastName();
		if (lastName == null) {
			lastName = ""; // empty string signifies broadest possible search
		}
		else {
			lastName = lastName.strip();
		}

		// find creators by last name
		Page<Creator> creatorsResults = findPaginatedForCreatorsLastName(page, lastName);
		if (creatorsResults.isEmpty()) {
			// no creators found
			result.rejectValue("lastName", "notFound", "not found");
			return "creators/findCreators";
		}

		if (creatorsResults.getTotalElements() == 1) {
			// 1 creator found
			creator = creatorsResults.iterator().next();
			return "redirect:/creators/" + creator.getId();
		}

		// multiple creators found
		return addPaginationModel(page, model, creatorsResults);
	}

	private String addPaginationModel(int page, Model model, Page<Creator> paginated) {
		List<Creator> listCreators = paginated.getContent();
		model.addAttribute("currentPage", page);
		model.addAttribute("totalPages", paginated.getTotalPages());
		model.addAttribute("totalItems", paginated.getTotalElements());
		model.addAttribute("listCreators", listCreators);
		return "creators/creatorsList";
	}

	private Page<Creator> findPaginatedForCreatorsLastName(int page, String lastname) {
		int pageSize = 5;
		Pageable pageable = PageRequest.of(page - 1, pageSize);
		return creators.findByLastNameStartingWith(lastname, pageable);
	}

	@GetMapping("/creators/{creatorId}/edit")
	public String initUpdateCreatorForm() {
		return VIEWS_CREATOR_CREATE_OR_UPDATE_FORM;
	}

	@PostMapping("/creators/{creatorId}/edit")
	public String processUpdateCreatorForm(@Valid Creator creator, BindingResult result, @PathVariable("creatorId") int creatorId,
			RedirectAttributes redirectAttributes) {
		if (result.hasErrors()) {
			redirectAttributes.addFlashAttribute("error", "There was an error in updating the creator.");
			return VIEWS_CREATOR_CREATE_OR_UPDATE_FORM;
		}

		if (!Objects.equals(creator.getId(), creatorId)) {
			result.rejectValue("id", "mismatch", "The creator ID in the form does not match the URL.");
			redirectAttributes.addFlashAttribute("error", "Creator ID mismatch. Please try again.");
			return "redirect:/creators/{creatorId}/edit";
		}

		creator.setId(creatorId);
		this.creators.save(creator);
		redirectAttributes.addFlashAttribute("message", "Creator Values Updated");
		return "redirect:/creators/{creatorId}";
	}

	/**
	 * Custom handler for displaying an creator.
	 * @param creatorId the ID of the creator to display
	 * @return a ModelMap with the model attributes for the view
	 */
	@GetMapping("/creators/{creatorId}")
	public ModelAndView showCreator(@PathVariable("creatorId") int creatorId) {
		ModelAndView mav = new ModelAndView("creators/creatorDetails");
		Optional<Creator> optionalCreator = this.creators.findById(creatorId);
		Creator creator = optionalCreator.orElseThrow(() -> new IllegalArgumentException(
				"Creator not found with id: " + creatorId + ". Please ensure the ID is correct "));
		mav.addObject(creator);
		return mav;
	}

}
