package com.space.satellite_service;

public class DuplicateEntityException extends RuntimeException {
	public DuplicateEntityException(String message) {
		super(message);
	}
}
