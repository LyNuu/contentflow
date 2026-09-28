package edu.itmo.devops.contentflow;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.restclient.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import edu.itmo.devops.contentflow.creator.Creator;
import edu.itmo.devops.contentflow.creator.CreatorRepository;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
public class ContentFlowConcurrencyTests {

	@LocalServerPort
	private int port;

	@Autowired
	private CreatorRepository creatorRepository;

	@Autowired
	private RestTemplateBuilder restTemplateBuilder;

	@Test
	public void testDuplicateChannelNameRaceConditionIsBlocked() throws Exception {
		int creatorId = 1;
		Optional<Creator> initialCreatorOpt = creatorRepository.findById(creatorId);
		assertThat(initialCreatorOpt).isPresent();
		Creator creator = initialCreatorOpt.get();

		int initialChannelCount = creator.getChannels().size();
		String duplicateChannelName = "ConcurrencyTestChannel";

		// Ensure duplicate channel name does not exist yet
		assertThat(creator.getChannel(duplicateChannelName)).isNull();

		RestTemplate template = restTemplateBuilder.baseUri("http://localhost:" + port).build();

		int threadCount = 2;
		ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
		CountDownLatch readyLatch = new CountDownLatch(threadCount);
		CountDownLatch startLatch = new CountDownLatch(1);
		CountDownLatch doneLatch = new CountDownLatch(threadCount);

		AtomicInteger completedRequestCount = new AtomicInteger(0);
		AtomicInteger transportFailureCount = new AtomicInteger(0);

		for (int i = 0; i < threadCount; i++) {
			executorService.submit(() -> {
				readyLatch.countDown();
				try {
					startLatch.await(); // Wait to start simultaneously

					HttpHeaders headers = new HttpHeaders();
					headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

					MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
					map.add("name", duplicateChannelName);
					map.add("launchDate", "2020-01-01");
					map.add("platform", "Telegram");

					HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(map, headers);

					ResponseEntity<String> response = template.postForEntity("/creators/" + creatorId + "/channels/new",
							request, String.class);

					if (response.getStatusCode().is2xxSuccessful()) {
						completedRequestCount.incrementAndGet();
					}
					else {
						transportFailureCount.incrementAndGet();
					}
				}
				catch (Exception e) {
					transportFailureCount.incrementAndGet();
				}
				finally {
					doneLatch.countDown();
				}
			});
		}

		try {
			boolean ready = readyLatch.await(10, TimeUnit.SECONDS);
			assertThat(ready).isTrue();
			startLatch.countDown();
			boolean completed = doneLatch.await(10, TimeUnit.SECONDS);
			assertThat(completed).isTrue();
		}
		finally {
			executorService.shutdown();
		}

		Creator updatedCreator = creatorRepository.findById(creatorId).get();
		int newChannelCount = updatedCreator.getChannels().size();

		System.out.println("--- Concurrency Test Assertions ---");
		System.out.println("Completed HTTP responses: " + completedRequestCount.get());
		System.out.println("Transport failures: " + transportFailureCount.get());
		System.out.println("Original Channel Count: " + initialChannelCount);
		System.out.println("Final Channel Count: " + newChannelCount);

		// Both requests must be handled, while the database keeps only one new row.
		assertThat(completedRequestCount.get()).isEqualTo(threadCount);
		assertThat(transportFailureCount.get()).isZero();
		assertThat(newChannelCount).isEqualTo(initialChannelCount + 1);

		long countWithDuplicateName = updatedCreator.getChannels()
			.stream()
			.filter(p -> duplicateChannelName.equalsIgnoreCase(p.getName()))
			.count();
		assertThat(countWithDuplicateName).isEqualTo(1);
	}

}
