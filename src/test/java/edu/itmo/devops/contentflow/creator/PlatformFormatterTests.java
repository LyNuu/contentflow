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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import java.text.ParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledInNativeImage;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Test class for {@link PlatformFormatter}
 *
 * @author Colin But
 */
@ExtendWith(MockitoExtension.class)
@DisabledInNativeImage
class PlatformFormatterTests {

	@Mock
	private PlatformRepository platforms;

	private PlatformFormatter platformFormatter;

	@BeforeEach
	void setup() {
		this.platformFormatter = new PlatformFormatter(platforms);
	}

	@Test
	void testPrint() {
		Platform platform = new Platform();
		platform.setName("Подкаст");
		String platformName = this.platformFormatter.print(platform, Locale.ENGLISH);
		assertThat(platformName).isEqualTo("Подкаст");
	}

	@Test
	void shouldParse() throws ParseException {
		given(platforms.findPlatforms()).willReturn(makePlatforms());
		Platform platform = platformFormatter.parse("Подкаст", Locale.ENGLISH);
		assertThat(platform.getName()).isEqualTo("Подкаст");
	}

	@Test
	void shouldThrowParseException() {
		given(platforms.findPlatforms()).willReturn(makePlatforms());
		Assertions.assertThrows(ParseException.class, () -> {
			platformFormatter.parse("Неизвестная площадка", Locale.ENGLISH);
		});
	}

	/**
	 * Helper method to produce some sample platforms just for test purpose
	 * @return {@link Collection} of {@link Platform}
	 */
	private List<Platform> makePlatforms() {
		List<Platform> platforms = new ArrayList<>();
		platforms.add(new Platform() {
			{
				setName("Telegram");
			}
		});
		platforms.add(new Platform() {
			{
				setName("Подкаст");
			}
		});
		return platforms;
	}

}
