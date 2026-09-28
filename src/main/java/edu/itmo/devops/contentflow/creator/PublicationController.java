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

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import jakarta.validation.Valid;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * @author Juergen Hoeller
 * @author Ken Krebs
 * @author Arjen Poutsma
 * @author Michael Isvy
 * @author Dave Syer
 * @author Wick Dynex
 */
@Controller
class PublicationController {

	private final CreatorRepository creators;

	public PublicationController(CreatorRepository creators) {
		this.creators = creators;
	}

	@InitBinder
	public void setAllowedFields(WebDataBinder dataBinder) {
		dataBinder.setDisallowedFields("id", "*.id");
	}

	/**
	 * Called before each and every @RequestMapping annotated method. 2 goals: - Make sure
	 * we always have fresh data - Since we do not use the session scope, make sure that
	 * Channel object always has an id (Even though id is not part of the form fields)
	 * @param channelId
	 * @return Channel
	 */
	@ModelAttribute("publication")
	public Publication loadChannelWithPublication(@PathVariable("creatorId") int creatorId, @PathVariable("channelId") int channelId,
			Map<String, Object> model) {
		Optional<Creator> optionalCreator = creators.findById(creatorId);
		Creator creator = optionalCreator.orElseThrow(() -> new IllegalArgumentException(
				"Creator not found with id: " + creatorId + ". Please ensure the ID is correct "));

		Channel channel = creator.getChannel(channelId);
		if (channel == null) {
			throw new IllegalArgumentException(
					"Channel with id " + channelId + " not found for creator with id " + creatorId + ".");
		}
		model.put("channel", channel);
		model.put("creator", creator);

		Publication publication = new Publication();
		channel.addPublication(publication);
		return publication;
	}

	@ModelAttribute("minPublicationDate")
	public LocalDate minPublicationDate() {
		return LocalDate.now().plusDays(1);
	}

	// Spring MVC calls method loadChannelWithPublication(...) before initNewPublicationForm is
	// called
	@GetMapping("/creators/{creatorId}/channels/{channelId}/publications/new")
	public String initNewPublicationForm() {
		return "channels/createOrUpdatePublicationForm";
	}

	// Spring MVC calls method loadChannelWithPublication(...) before processNewPublicationForm is
	// called
	@PostMapping("/creators/{creatorId}/channels/{channelId}/publications/new")
	public String processNewPublicationForm(@ModelAttribute Creator creator, @PathVariable int channelId, @Valid Publication publication,
			BindingResult result, RedirectAttributes redirectAttributes) {
		if (publication.getDate() != null && !publication.getDate().isAfter(LocalDate.now())) {
			result.rejectValue("date", "typeMismatch.publicationDate");
		}

		if (result.hasErrors()) {
			return "channels/createOrUpdatePublicationForm";
		}

		creator.addPublication(channelId, publication);
		this.creators.save(creator);
		redirectAttributes.addFlashAttribute("message", "Публикация добавлена в контент-план");
		return "redirect:/creators/{creatorId}";
	}

}
