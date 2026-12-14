package com.space.ground_station_service;

public class DuplicateEntityException extends RuntimeException {
	public DuplicateEntityException(String message) {
		super(message);
	}
}
