/* Copyright 2012-2025 the original author or authors. Licensed under Apache 2.0. */
package edu.itmo.devops.contentflow.creator;

import edu.itmo.devops.contentflow.model.NamedEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** Distribution platform or format used by a content channel. */
@Entity
@Table(name = "platforms")
public class Platform extends NamedEntity { }
