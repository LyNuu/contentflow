package edu.itmo.devops.contentflow.system;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.info.BuildProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class CourseBuildInfo {

	private final String version;
	private final String commit;

	@Autowired
	public CourseBuildInfo(ObjectProvider<BuildProperties> buildPropertiesProvider) {
		this(buildPropertiesProvider.getIfAvailable());
	}

	private CourseBuildInfo(BuildProperties build) {
		this.version = build != null && StringUtils.hasText(build.getVersion()) ? build.getVersion() : "dev";
		String buildCommit = build != null ? build.get("commit") : null;
		this.commit = StringUtils.hasText(buildCommit) ? buildCommit : "unknown";
	}

	static CourseBuildInfo fallback() {
		return new CourseBuildInfo((BuildProperties) null);
	}

	public String getVersion() {
		return this.version;
	}

	public String getCommit() {
		return this.commit;
	}

}
