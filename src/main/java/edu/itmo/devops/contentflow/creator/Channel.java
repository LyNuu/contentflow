/* Copyright 2012-2025 the original author or authors. Licensed under Apache 2.0. */
package edu.itmo.devops.contentflow.creator;

import java.time.LocalDate;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

import org.springframework.format.annotation.DateTimeFormat;

import edu.itmo.devops.contentflow.model.NamedEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

/** A public channel, stream, community or media profile owned by a creator. */
@Entity
@Table(name = "channels")
public class Channel extends NamedEntity {

    @Column
    private String handle;

    @Column(name = "launch_date")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate launchDate;

    @ManyToOne
    @JoinColumn(name = "platform_id")
    private Platform platform;

    @OneToMany(cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JoinColumn(name = "channel_id")
    @OrderBy("date ASC")
    private final Set<Publication> publications = new LinkedHashSet<>();

    public String getHandle() { return this.handle; }
    public void setHandle(String handle) { this.handle = handle; }
    public LocalDate getLaunchDate() { return this.launchDate; }
    public void setLaunchDate(LocalDate launchDate) { this.launchDate = launchDate; }
    public Platform getPlatform() { return this.platform; }
    public void setPlatform(Platform platform) { this.platform = platform; }
    public Collection<Publication> getPublications() { return this.publications; }
    public void addPublication(Publication publication) { getPublications().add(publication); }
}
