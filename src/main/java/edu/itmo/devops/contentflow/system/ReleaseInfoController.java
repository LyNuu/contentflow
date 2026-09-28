package edu.itmo.devops.contentflow.system;

import java.util.Map;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class ReleaseInfoController {

	private final CourseBuildInfo buildInfo;
	private final CourseRuntimeProperties runtimeProperties;

	ReleaseInfoController(ObjectProvider<CourseBuildInfo> buildInfoProvider,
			ObjectProvider<CourseRuntimeProperties> runtimePropertiesProvider) {
		this.buildInfo = buildInfoProvider.getIfAvailable(CourseBuildInfo::fallback);
		this.runtimeProperties = runtimePropertiesProvider.getIfAvailable(() -> new CourseRuntimeProperties("local"));
	}

	@GetMapping("/version")
	Map<String, String> version() {
		return Map.of("version", this.buildInfo.getVersion(), "commit", this.buildInfo.getCommit(), "environment",
				this.runtimeProperties.environment());
	}

}
