package com.space.scheduling_service;

record SatelliteDetails(Long id, String name, String type, int priority, String status) {
}

record StationDetails(Long id, String name, String location, int channelCapacity, String status) {
}
