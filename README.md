# Distributed Room Reservation System

A distributed room reservation system built with Java and RabbitMQ. Developed as part of the Parallel Computing course at Saxion University of Applied Sciences.

The project demonstrates asynchronous communication, message-driven architecture, and concurrent programming in a distributed environment.

## Features

- Dynamic discovery of available buildings
- Room reservation, confirmation, and cancellation
- Heartbeat-based building availability monitoring
- Timeout handling for reservation management requests
- Synchronized reservation operations
- UUID-based reservation identification
- Interactive command-line interface

## Architecture

The system consists of three independently running components:

- **Client Agent** — handles user requests and asynchronously receives responses.
- **Rental Agent** — coordinates reservations, tracks available buildings, and routes messages between clients and building agents.
- **Building Agent** — manages room availability, reservation state, and periodic heartbeat messages.

All components communicate asynchronously through RabbitMQ using direct and fanout exchanges.

## Technical Highlights

- Asynchronous message-driven communication
- Publish/subscribe and request/response messaging patterns
- Message routing using RabbitMQ exchanges and routing keys
- Concurrent programming with synchronized methods and ConcurrentHashMap
- Heartbeat monitoring and scheduled tasks
- JSON serialization and deserialization using Jackson

## Tech Stack

- Java 25
- RabbitMQ / AMQP
- Maven
- Jackson

## Getting Started

### Prerequisites

- JDK 25
- Maven
- Running RabbitMQ broker

### Setup

1. Clone the repository.
2. Configure the RabbitMQ connection in `src/main/resources/nl/saxion/paracomp/rabbitmq.properties`.
3. Build the project using `mvn clean package`.
4. Launch the following classes as separate processes:
   - `RentalAgent`
   - `BuildingAgent`
   - `ClientUI`

Multiple building agents can be launched with different names to simulate a distributed environment.

## Documentation

Architecture diagrams and message flow diagrams are included in the project resources. Additional project documentation is available in the `doc` directory.

## Project Context

Second-year Software Engineering assignment at Saxion University of Applied Sciences, focused on distributed systems, asynchronous messaging, and concurrent programming.
