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
import java.util.Collection;
import java.util.Objects;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import jakarta.validation.Valid;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * @author Juergen Hoeller
 * @author Ken Krebs
 * @author Arjen Poutsma
 * @author Wick Dynex
 */
@Controller
@RequestMapping("/creators/{creatorId}")
class ChannelController {

	private static final String VIEWS_CHANNEL_CREATE_OR_UPDATE_FORM = "channels/createOrUpdateChannelForm";

	private final CreatorRepository creators;

	private final PlatformRepository platforms;

	public ChannelController(CreatorRepository creators, PlatformRepository platforms) {
		this.creators = creators;
		this.platforms = platforms;
	}

	@ModelAttribute("platforms")
	public Collection<Platform> populatePlatforms() {
		return this.platforms.findPlatforms();
	}

	@ModelAttribute("creator")
	public Creator findCreator(@PathVariable("creatorId") int creatorId) {
		Optional<Creator> optionalCreator = this.creators.findById(creatorId);
		Creator creator = optionalCreator.orElseThrow(() -> new IllegalArgumentException(
				"Creator not found with id: " + creatorId + ". Please ensure the ID is correct "));
		return creator;
	}

	@ModelAttribute("channel")
	public Channel findChannel(@PathVariable("creatorId") int creatorId,
			@PathVariable(name = "channelId", required = false) Integer channelId) {

		if (channelId == null) {
			return new Channel();
		}

		Optional<Creator> optionalCreator = this.creators.findById(creatorId);
		Creator creator = optionalCreator.orElseThrow(() -> new IllegalArgumentException(
				"Creator not found with id: " + creatorId + ". Please ensure the ID is correct "));
		return creator.getChannel(channelId);
	}

	@InitBinder("creator")
	public void initCreatorBinder(WebDataBinder dataBinder) {
		dataBinder.setDisallowedFields("id", "*.id");
	}

	@InitBinder("channel")
	public void initChannelBinder(WebDataBinder dataBinder) {
		dataBinder.setValidator(new ChannelValidator());
		dataBinder.setDisallowedFields("id", "*.id");
	}

	@GetMapping("/channels/new")
	public String initCreationForm(Creator creator, ModelMap model) {
		Channel channel = new Channel();
		creator.addChannel(channel);
		return VIEWS_CHANNEL_CREATE_OR_UPDATE_FORM;
	}

	@PostMapping("/channels/new")
	public String processCreationForm(Creator creator, @Valid Channel channel, BindingResult result,
			RedirectAttributes redirectAttributes) {

		if (StringUtils.hasText(channel.getName()) && channel.isNew() && creator.getChannel(channel.getName(), true) != null) {
			result.rejectValue("name", "duplicate", "already exists");
		}

		LocalDate currentDate = LocalDate.now();
		if (channel.getLaunchDate() != null && channel.getLaunchDate().isAfter(currentDate)) {
			result.rejectValue("launchDate", "typeMismatch.launchDate");
		}

		if (result.hasErrors()) {
			return VIEWS_CHANNEL_CREATE_OR_UPDATE_FORM;
		}

		try {
			creator.addChannel(channel);
			this.creators.saveAndFlush(creator);
		}
		catch (DataIntegrityViolationException ex) {
			if (!isDuplicateChannelNameViolation(ex)) {
				throw ex;
			}
			result.rejectValue("name", "duplicate", "already exists");
			return VIEWS_CHANNEL_CREATE_OR_UPDATE_FORM;
		}
		redirectAttributes.addFlashAttribute("message", "Канал добавлен");
		return "redirect:/creators/{creatorId}";
	}

	@GetMapping("/channels/{channelId}/edit")
	public String initUpdateForm() {
		return VIEWS_CHANNEL_CREATE_OR_UPDATE_FORM;
	}

	@PostMapping("/channels/{channelId}/edit")
	public String processUpdateForm(Creator creator, @Valid Channel channel, BindingResult result,
			RedirectAttributes redirectAttributes) {

		String channelName = channel.getName();

		// checking if the channel name already exists for the creator
		if (StringUtils.hasText(channelName)) {
			Channel existingChannel = creator.getChannel(channelName, false);
			if (existingChannel != null && !Objects.equals(existingChannel.getId(), channel.getId())) {
				result.rejectValue("name", "duplicate", "already exists");
			}
		}

		LocalDate currentDate = LocalDate.now();
		if (channel.getLaunchDate() != null && channel.getLaunchDate().isAfter(currentDate)) {
			result.rejectValue("launchDate", "typeMismatch.launchDate");
		}

		if (result.hasErrors()) {
			return VIEWS_CHANNEL_CREATE_OR_UPDATE_FORM;
		}

		try {
			updateChannelDetails(creator, channel);
		}
		catch (DataIntegrityViolationException ex) {
			if (!isDuplicateChannelNameViolation(ex)) {
				throw ex;
			}
			result.rejectValue("name", "duplicate", "already exists");
			return VIEWS_CHANNEL_CREATE_OR_UPDATE_FORM;
		}
		redirectAttributes.addFlashAttribute("message", "Канал обновлён");
		return "redirect:/creators/{creatorId}";
	}

	/**
	 * Updates the channel details if it exists or adds a new channel to the creator.
	 * @param creator The creator of the channel
	 * @param channel The channel with updated details
	 */
	private void updateChannelDetails(Creator creator, Channel channel) {
		Integer id = channel.getId();
		Assert.state(id != null, "'channel.getId()' must not be null");
		Channel existingChannel = creator.getChannel(id);
		if (existingChannel != null) {
			// Update existing channel's properties
			existingChannel.setName(channel.getName());
			existingChannel.setHandle(channel.getHandle());
			existingChannel.setLaunchDate(channel.getLaunchDate());
			existingChannel.setPlatform(channel.getPlatform());
		}
		else {
			creator.addChannel(channel);
		}
		this.creators.saveAndFlush(creator);
	}

	private boolean isDuplicateChannelNameViolation(DataIntegrityViolationException ex) {
		String message = ex.getMessage();
		return message != null && message.toLowerCase().contains("unique_creator_channel_name");
	}

}
