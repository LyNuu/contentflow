package edu.itmo.devops.contentflow.system;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
class ReleaseInfoModelAdvice {

	private final CourseBuildInfo buildInfo;
	private final CourseRuntimeProperties runtimeProperties;

	ReleaseInfoModelAdvice(ObjectProvider<CourseBuildInfo> buildInfoProvider,
			ObjectProvider<CourseRuntimeProperties> runtimePropertiesProvider) {
		this.buildInfo = buildInfoProvider.getIfAvailable(CourseBuildInfo::fallback);
		this.runtimeProperties = runtimePropertiesProvider.getIfAvailable(() -> new CourseRuntimeProperties("local"));
	}

	@ModelAttribute("courseBuild")
	CourseBuildInfo courseBuild() {
		return this.buildInfo;
	}

	@ModelAttribute("courseRuntime")
	CourseRuntimeProperties courseRuntime() {
		return this.runtimeProperties;
	}

}
