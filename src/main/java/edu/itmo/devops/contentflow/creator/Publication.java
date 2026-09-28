/* Copyright 2012-2025 the original author or authors. Licensed under Apache 2.0. */
package edu.itmo.devops.contentflow.creator;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import edu.itmo.devops.contentflow.model.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;

/** A planned or released content item associated with a channel. */
@Entity
@Table(name = "publications")
public class Publication extends BaseEntity {

    public enum Status { DRAFT, SCHEDULED, PUBLISHED, CANCELLED }

    @Column(name = "publication_date")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate date;

    @NotBlank
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.SCHEDULED;

    public Publication() { this.date = LocalDate.now().plusDays(1); }
    public LocalDate getDate() { return this.date; }
    public void setDate(LocalDate date) { this.date = date; }
    public String getDescription() { return this.description; }
    public void setDescription(String description) { this.description = description; }
    public Status getStatus() { return this.status; }
    public void setStatus(Status status) { this.status = status; }
}
