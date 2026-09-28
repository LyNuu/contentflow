/*
 * Copyright 2012-2025 the original author or authors.
 * Licensed under the Apache License, Version 2.0.
 */
package edu.itmo.devops.contentflow.creator;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.springframework.core.style.ToStringCreator;
import org.springframework.util.Assert;

import edu.itmo.devops.contentflow.model.Person;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Author or team that owns one or more content channels. */
@Entity
@Table(name = "creators")
public class Creator extends Person {

    @Column
    @NotBlank
    private String alias;

    @Column
    @NotBlank
    private String city;

    @Column
    @NotBlank
    @Pattern(regexp = "(@[A-Za-z0-9_]{3,32}|\\+7\\d{10}|\\d{10})", message = "{contact.invalid}")
    private String contact;

    @OneToMany(cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JoinColumn(name = "creator_id")
    @OrderBy("name")
    private final List<Channel> channels = new ArrayList<>();

    public String getAlias() { return this.alias; }
    public void setAlias(String alias) { this.alias = alias; }
    public String getCity() { return this.city; }
    public void setCity(String city) { this.city = city; }
    public String getContact() { return this.contact; }
    public void setContact(String contact) { this.contact = contact; }
    public List<Channel> getChannels() { return this.channels; }

    public void addChannel(Channel channel) {
        if (channel.isNew()) getChannels().add(channel);
    }

    public Channel getChannel(String name) { return getChannel(name, false); }

    public Channel getChannel(Integer id) {
        for (Channel channel : getChannels()) {
            if (!channel.isNew() && Objects.equals(channel.getId(), id)) return channel;
        }
        return null;
    }

    public Channel getChannel(String name, boolean ignoreNew) {
        for (Channel channel : getChannels()) {
            String candidate = channel.getName();
            if (candidate != null && candidate.equalsIgnoreCase(name) && (!ignoreNew || !channel.isNew())) return channel;
        }
        return null;
    }

    public void addPublication(Integer channelId, Publication publication) {
        Assert.notNull(channelId, "Channel identifier must not be null");
        Assert.notNull(publication, "Publication must not be null");
        Channel channel = getChannel(channelId);
        Assert.notNull(channel, "Unknown channel identifier");
        channel.addPublication(publication);
    }

    @Override
    public String toString() {
        return new ToStringCreator(this).append("id", getId()).append("new", isNew())
            .append("lastName", getLastName()).append("firstName", getFirstName())
            .append("alias", alias).append("city", city).append("contact", contact).toString();
    }
}
