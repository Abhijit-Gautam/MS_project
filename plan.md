# Satellite Ground Station Scheduling Platform

## Setup and Project Plan

### Project Goal

Build a microservices application for managing satellite communication bookings with ground stations. The system will store satellite, station, and scheduling data separately, detect overlapping booking requests, and assign an alternative slot when possible.

### Minimum Requirements

- At least three Spring Boot microservices
- At least three databases, with one database owned by each service
- Java 24 and JDK 24
- MySQL, installed locally without Docker
- Spring Initializr for generating the projects
- Maven Wrapper for builds; a separate Maven installation is not required

## Step 1: Check Java

Open PowerShell and run:

- `java -version`
- `javac -version`

Both commands should report version 24. If either command is not recognized or reports a different version, fix the Java `PATH` or `JAVA_HOME` configuration before continuing.

## Step 2: Install MySQL

1. Download MySQL Community Edition for Windows from [MySQL Community Downloads](https://dev.mysql.com/downloads/installer/).
2. Install MySQL Server and MySQL Workbench.
3. Set a root password during setup and keep it available for local development.
4. Open MySQL Workbench and confirm that you can connect to the local MySQL server.

One local MySQL server will host three separate databases. Each service will connect only to its own database.

## Step 3: Install VS Code Extensions

In VS Code, open Extensions with `Ctrl+Shift+X` and install:

- **Extension Pack for Java**
- **Spring Boot Extension Pack**

These provide Java language support, running and debugging tools, Spring Boot support, and Spring Initializr integration.

## Step 4: Generate the Spring Boot Projects

Use [Spring Initializr](https://start.spring.io/) to generate three separate Maven projects. Use the same Spring Boot version and Java 24 for each.

For each project, select:

- Project: Maven
- Language: Java
- Packaging: Jar
- Java: 24
- Dependencies:
  - Spring Web
  - Spring Data JPA
  - MySQL Driver
  - Validation

Generate these projects:

1. `satellite-service`
2. `ground-station-service`
3. `scheduling-service`

Extract the generated projects into one parent folder, then open that parent folder in VS Code. Keep each service as its own Spring Boot application.

## Step 5: Create the Databases

In MySQL Workbench, create three databases:

- `satellite_db`
- `ground_station_db`
- `scheduling_db`

Each service will use its own database:

- `satellite-service` → `satellite_db`
- `ground-station-service` → `ground_station_db`
- `scheduling-service` → `scheduling_db`

db is created, 
password:P@ss123
use this for configuration


For the first local version, the services can use a dedicated development database user or the local MySQL account configured during installation. Database credentials should be kept in each service's local configuration and not committed to a public repository.

## Step 6: Implement the Services

### Satellite Service

- Register satellites
- List and retrieve satellite details
- Store satellite name, type, priority, and status
- Use `satellite_db`

### Ground Station Service

- Register ground stations
- List and retrieve station details
- Store station location, channel capacity, and status
- Use `ground_station_db`

### Scheduling Service

- Accept booking requests for a satellite and ground station
- Check for overlapping bookings
- Apply a simple conflict rule, such as higher priority first
- Confirm a booking or assign an available alternative slot
- Use `scheduling_db`
- Call the satellite and ground station services over HTTP when it needs their data

The scheduling service will own conflict detection and resolution in the minimum version. This keeps the project to three services while preserving the core scheduling behavior.

## Step 7: Run and Demonstrate

Start MySQL, then run each Spring Boot service from VS Code or with its Maven Wrapper.

For the demo:

1. Register two or more satellites.
2. Register at least one ground station.
3. Submit a booking request.
4. Submit another request that overlaps the first.
5. Show the conflict result and the alternative slot, if one is available.
6. Confirm that each service stores its data in its own database.

Postman is optional for sending requests. A VS Code REST Client extension can also be used.

## Scope for the Minimum Version

Included:

- Three Spring Boot microservices
- Three separate MySQL databases on one local MySQL server
- HTTP communication between services
- Booking and overlap checks
- A basic priority rule and alternative-slot handling

Not required for the first version:

- Docker
- Kafka or RabbitMQ
- A separate notification service
- An API gateway
- Cloud deployment

These can be added later if required by the lab rubric.