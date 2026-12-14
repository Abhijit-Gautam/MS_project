package com.space.ground_station_service;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "ground_stations")
public class GroundStation {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true)
	private String name;

	@Column(nullable = false)
	private String location;

	@Column(nullable = false)
	private int channelCapacity;

	@Column(nullable = false)
	private String status = "ACTIVE";

	protected GroundStation() {
	}

	public GroundStation(String name, String location, int channelCapacity, String status) {
		this.name = name;
		this.location = location;
		this.channelCapacity = channelCapacity;
		this.status = status == null ? "ACTIVE" : status;
	}

	public Long getId() { return id; }
	public String getName() { return name; }
	public String getLocation() { return location; }
	public int getChannelCapacity() { return channelCapacity; }
	public String getStatus() { return status; }
}
