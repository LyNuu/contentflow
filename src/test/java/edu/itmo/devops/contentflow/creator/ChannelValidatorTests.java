/*
 * Copyright 2012-2024 the original author or authors.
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
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.validation.Errors;
import org.springframework.validation.MapBindingResult;

import java.time.LocalDate;
import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test class for {@link ChannelValidator}
 *
 * @author Wick Dynex
 */
@ExtendWith(MockitoExtension.class)
@DisabledInNativeImage
class ChannelValidatorTests {

	private ChannelValidator channelValidator;

	private Channel channel;

	private Platform platform;

	private Errors errors;

	private static final String channelName = "Тестовый канал";

	private static final String platformName = "Telegram";

	private static final LocalDate channelLaunchDate = LocalDate.of(1990, 1, 1);

	@BeforeEach
	void setUp() {
		channelValidator = new ChannelValidator();
		channel = new Channel();
		platform = new Platform();
		errors = new MapBindingResult(new HashMap<>(), "channel");
	}

	@Test
	void supportsChannelClass() {
		assertTrue(channelValidator.supports(Channel.class));
	}

	@Test
	void doesNotSupportNonChannelClass() {
		assertFalse(channelValidator.supports(String.class));
	}

	@Test
	void validate() {
		platform.setName(platformName);
		channel.setName(channelName);
		channel.setPlatform(platform);
		channel.setLaunchDate(channelLaunchDate);

		channelValidator.validate(channel, errors);

		assertFalse(errors.hasErrors());
	}

	@Nested
	class ValidateHasErrors {

		@Test
		void validateWithInvalidChannelName() {
			platform.setName(platformName);
			channel.setName("");
			channel.setPlatform(platform);
			channel.setLaunchDate(channelLaunchDate);

			channelValidator.validate(channel, errors);

			assertTrue(errors.hasFieldErrors("name"));
		}

		@Test
		void validateWithInvalidPlatform() {
			channel.setName(channelName);
			channel.setPlatform(null);
			channel.setLaunchDate(channelLaunchDate);

			channelValidator.validate(channel, errors);

			assertTrue(errors.hasFieldErrors("platform"));
		}

		@Test
		void validateWithInvalidLaunchDate() {
			platform.setName(platformName);
			channel.setName(channelName);
			channel.setPlatform(platform);
			channel.setLaunchDate(null);

			channelValidator.validate(channel, errors);

			assertTrue(errors.hasFieldErrors("launchDate"));
		}

	}

}
