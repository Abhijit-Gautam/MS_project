package com.space.satellite_service;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "satellites")
public class Satellite {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true)
	private String name;

	@Column(nullable = false)
	private String type;

	@Column(nullable = false)
	private int priority;

	@Column(nullable = false)
	private String status = "ACTIVE";

	protected Satellite() {
	}

	public Satellite(String name, String type, int priority, String status) {
		this.name = name;
		this.type = type;
		this.priority = priority;
		this.status = status == null ? "ACTIVE" : status;
	}

	public Long getId() { return id; }
	public String getName() { return name; }
	public String getType() { return type; }
	public int getPriority() { return priority; }
	public String getStatus() { return status; }
}
