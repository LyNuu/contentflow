package edu.itmo.devops.contentflow.system;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("course.runtime")
public record CourseRuntimeProperties(String environment) {
}
