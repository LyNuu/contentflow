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

package edu.itmo.devops.contentflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.springframework.dao.DataIntegrityViolationException;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import edu.itmo.devops.contentflow.creator.Creator;
import edu.itmo.devops.contentflow.creator.CreatorRepository;
import edu.itmo.devops.contentflow.creator.Channel;
import edu.itmo.devops.contentflow.creator.Platform;
import edu.itmo.devops.contentflow.creator.PlatformRepository;
import edu.itmo.devops.contentflow.creator.Publication;
import edu.itmo.devops.contentflow.specialist.Specialist;
import edu.itmo.devops.contentflow.specialist.SpecialistRepository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Integration test of the Service and the Repository layer.
 * <p>
 * ContentServiceTests subclasses benefit from the following services provided
 * by the Spring TestContext Framework:
 * </p>
 * <ul>
 * <li><strong>Spring IoC container caching</strong> which spares us unnecessary set up
 * time between test execution.</li>
 * <li><strong>Dependency Injection</strong> of test fixture instances, meaning that we
 * don't need to perform application context lookups. See the use of
 * {@link Autowired @Autowired} on the <code> </code> instance variable, which uses
 * autowiring <em>by type</em>.
 * <li><strong>Transaction management</strong>, meaning each test method is executed in
 * its own transaction, which is automatically rolled back by default. Thus, even if tests
 * insert or otherwise change database state, there is no need for a teardown or cleanup
 * script.
 * <li>An {@link org.springframework.context.ApplicationContext ApplicationContext} is
 * also inherited and can be used for explicit bean lookup if necessary.</li>
 * </ul>
 *
 * @author Ken Krebs
 * @author Rod Johnson
 * @author Juergen Hoeller
 * @author Sam Brannen
 * @author Michael Isvy
 * @author Dave Syer
 */
@DataJpaTest
// Ensure that if the mysql profile is active we connect to the real database:
@AutoConfigureTestDatabase(replace = Replace.NONE)
// @TestPropertySource("/application-postgres.properties")
class ContentServiceTests {

	@Autowired
	protected CreatorRepository creators;

	@Autowired
	protected PlatformRepository platforms;

	@Autowired
	protected SpecialistRepository specialists;

	private final Pageable pageable = Pageable.unpaged();

	@Test
	void shouldFindCreatorsByLastName() {
		Page<Creator> creators = this.creators.findByLastNameStartingWith("Смир", pageable);
		assertThat(creators).hasSize(2);

		creators = this.creators.findByLastNameStartingWith("NoSuchCreator", pageable);
		assertThat(creators).isEmpty();
	}

	@Test
	void shouldFindSingleCreatorWithChannel() {
		Optional<Creator> optionalCreator = this.creators.findById(1);
		assertThat(optionalCreator).isPresent();
		Creator creator = optionalCreator.get();
		assertThat(creator.getLastName()).startsWith("Волков");
		assertThat(creator.getChannels()).hasSize(1);
		assertThat(creator.getChannels().get(0).getPlatform()).isNotNull();
		assertThat(creator.getChannels().get(0).getPlatform().getName()).isEqualTo("Telegram");
	}

	@Test
	@Transactional
	void shouldInsertCreator() {
		Page<Creator> creators = this.creators.findByLastNameStartingWith("Schultz", pageable);
		int found = (int) creators.getTotalElements();

		Creator creator = new Creator();
		creator.setFirstName("Sam");
		creator.setLastName("Schultz");
		creator.setAlias("Тестовый медиапроект");
		creator.setCity("Казань");
		creator.setContact("@test_creator");
		this.creators.save(creator);
		assertThat(creator.getId()).isNotZero();

		creators = this.creators.findByLastNameStartingWith("Schultz", pageable);
		assertThat(creators.getTotalElements()).isEqualTo(found + 1);
	}

	@Test
	@Transactional
	void shouldUpdateCreator() {
		Optional<Creator> optionalCreator = this.creators.findById(1);
		assertThat(optionalCreator).isPresent();
		Creator creator = optionalCreator.get();
		String oldLastName = creator.getLastName();
		String newLastName = oldLastName + "X";

		creator.setLastName(newLastName);
		this.creators.save(creator);

		// retrieving new name from database
		optionalCreator = this.creators.findById(1);
		assertThat(optionalCreator).isPresent();
		creator = optionalCreator.get();
		assertThat(creator.getLastName()).isEqualTo(newLastName);
	}

	@Test
	void shouldFindAllPlatforms() {
		Collection<Platform> platforms = this.platforms.findPlatforms();

		Platform platform1 = EntityUtils.getById(platforms, Platform.class, 1);
		assertThat(platform1.getName()).isEqualTo("Telegram");
		Platform platform4 = EntityUtils.getById(platforms, Platform.class, 4);
		assertThat(platform4.getName()).isEqualTo("Стриминг");
	}

	@Test
	@Transactional
	void shouldInsertChannelIntoDatabaseAndGenerateId() {
		Optional<Creator> optionalCreator = this.creators.findById(6);
		assertThat(optionalCreator).isPresent();
		Creator creator6 = optionalCreator.get();

		int found = creator6.getChannels().size();

		Channel channel = new Channel();
		channel.setName("Новый канал");
		Collection<Platform> platforms = this.platforms.findPlatforms();
		channel.setPlatform(EntityUtils.getById(platforms, Platform.class, 2));
		channel.setLaunchDate(LocalDate.now());
		creator6.addChannel(channel);
		assertThat(creator6.getChannels()).hasSize(found + 1);

		this.creators.save(creator6);

		optionalCreator = this.creators.findById(6);
		assertThat(optionalCreator).isPresent();
		creator6 = optionalCreator.get();
		assertThat(creator6.getChannels()).hasSize(found + 1);
		// checks that id has been generated
		channel = creator6.getChannel("Новый канал");
		assertThat(channel.getId()).isNotNull();
	}

	@Test
	@Transactional
	void shouldUpdateChannelName() {
		Optional<Creator> optionalCreator = this.creators.findById(6);
		assertThat(optionalCreator).isPresent();
		Creator creator6 = optionalCreator.get();

		Channel channel7 = creator6.getChannel(7);
		String oldName = channel7.getName();

		String newName = oldName + "X";
		channel7.setName(newName);
		this.creators.save(creator6);

		optionalCreator = this.creators.findById(6);
		assertThat(optionalCreator).isPresent();
		creator6 = optionalCreator.get();
		channel7 = creator6.getChannel(7);
		assertThat(channel7.getName()).isEqualTo(newName);
	}

	@Test
	void shouldFindSpecialists() {
		Collection<Specialist> specialists = this.specialists.findAll();

		Specialist specialist = EntityUtils.getById(specialists, Specialist.class, 3);
		assertThat(specialist.getLastName()).isEqualTo("Кузнецов");
		assertThat(specialist.getNrOfExpertises()).isEqualTo(2);
		assertThat(specialist.getExpertises().get(0).getName()).isEqualTo("аналитика");
		assertThat(specialist.getExpertises().get(1).getName()).isEqualTo("работа с сообществом");
	}

	@Test
	@Transactional
	void shouldAddNewPublicationForChannel() {
		Optional<Creator> optionalCreator = this.creators.findById(6);
		assertThat(optionalCreator).isPresent();
		Creator creator6 = optionalCreator.get();

		Channel channel7 = creator6.getChannel(7);
		int found = channel7.getPublications().size();
		Publication publication = new Publication();
		publication.setDescription("test");

		creator6.addPublication(channel7.getId(), publication);
		this.creators.save(creator6);

		assertThat(channel7.getPublications()) //
			.hasSize(found + 1) //
			.allMatch(value -> value.getId() != null);
	}

	@Test
	void shouldFindPublicationsByChannelId() {
		Optional<Creator> optionalCreator = this.creators.findById(6);
		assertThat(optionalCreator).isPresent();
		Creator creator6 = optionalCreator.get();

		Channel channel7 = creator6.getChannel(7);
		Collection<Publication> publications = channel7.getPublications();

		assertThat(publications) //
			.hasSize(2) //
			.element(0)
			.extracting(Publication::getDate)
			.isNotNull();
	}

	@Test
	@Transactional
	void shouldFailToInsertDuplicateChannelNameForSameCreator() {
		Optional<Creator> optionalCreator = this.creators.findById(1);
		assertThat(optionalCreator).isPresent();
		Creator creator = optionalCreator.get();

		Channel channel1 = new Channel();
		channel1.setName("DuplicateChannelName");
		Collection<Platform> platforms = this.platforms.findPlatforms();
		channel1.setPlatform(EntityUtils.getById(platforms, Platform.class, 1));
		channel1.setLaunchDate(LocalDate.now());
		creator.addChannel(channel1);
		this.creators.saveAndFlush(creator);

		Channel channel2 = new Channel();
		channel2.setName("duplicatechannelname"); // Case-insensitive duplicate name
		channel2.setPlatform(EntityUtils.getById(platforms, Platform.class, 1));
		channel2.setLaunchDate(LocalDate.now());
		creator.addChannel(channel2);

		assertThrows(DataIntegrityViolationException.class, () -> {
			this.creators.saveAndFlush(creator);
		});
	}

	@Test
	@Transactional
	void shouldAllowSameChannelNameForDifferentCreators() {
		Collection<Platform> platforms = this.platforms.findPlatforms();
		Platform telegramPlatform = EntityUtils.getById(platforms, Platform.class, 1);

		Optional<Creator> creator1Opt = this.creators.findById(1);
		assertThat(creator1Opt).isPresent();
		Creator creator1 = creator1Opt.get();

		Channel channel1 = new Channel();
		channel1.setName("SameChannelName");
		channel1.setPlatform(telegramPlatform);
		channel1.setLaunchDate(LocalDate.now());
		creator1.addChannel(channel1);
		this.creators.saveAndFlush(creator1);

		Optional<Creator> creator2Opt = this.creators.findById(2);
		assertThat(creator2Opt).isPresent();
		Creator creator2 = creator2Opt.get();

		Channel channel2 = new Channel();
		channel2.setName("samechannelname"); // Case-insensitive duplicate name, but for a
										// different creator
		channel2.setPlatform(telegramPlatform);
		channel2.setLaunchDate(LocalDate.now());
		creator2.addChannel(channel2);

		// Saving for different creator should succeed
		this.creators.saveAndFlush(creator2);

		// Verify both exist
		assertThat(creator1.getChannel("SameChannelName")).isNotNull();
		assertThat(creator2.getChannel("samechannelname")).isNotNull();
	}

}
