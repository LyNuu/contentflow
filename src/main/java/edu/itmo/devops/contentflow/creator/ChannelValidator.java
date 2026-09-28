/* Copyright 2012-2025 the original author or authors. Licensed under Apache 2.0. */
package edu.itmo.devops.contentflow.creator;

import org.springframework.util.StringUtils;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;

/** Validator for the channel form. */
public class ChannelValidator implements Validator {
    private static final String REQUIRED = "required";

    @Override
    public void validate(Object value, Errors errors) {
        Channel channel = (Channel) value;
        if (!StringUtils.hasText(channel.getName())) errors.rejectValue("name", REQUIRED, REQUIRED);
        if (channel.isNew() && channel.getPlatform() == null) errors.rejectValue("platform", REQUIRED, REQUIRED);
        if (channel.getLaunchDate() == null) errors.rejectValue("launchDate", REQUIRED, REQUIRED);
    }

    @Override
    public boolean supports(Class<?> clazz) { return Channel.class.isAssignableFrom(clazz); }
}
