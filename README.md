# Distributed Room Reservation System

A distributed room reservation system built with Java and RabbitMQ. Independent client, rental and building agents communicate asynchronously through a message broker to discover buildings, reserve rooms and manage reservations.

Developed as part of the Parallel Computing course at Saxion University of Applied Sciences.

![Java](https://img.shields.io/badge/Java-25-ED8B00?logo=openjdk&logoColor=white)
![RabbitMQ](https://img.shields.io/badge/RabbitMQ-AMQP-FF6600?logo=rabbitmq&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-Build-C71A36?logo=apachemaven&logoColor=white)

## Features

- Dynamic building discovery through periodic heartbeat messages.
- Room reservations with capacity checks and unique reservation IDs.
- Reservation confirmation and cancellation.
- Asynchronous request/response and publish/subscribe communication.
- Timeout handling for unanswered reservation management requests.
- Synchronized reservation operations and concurrent timeout tracking.
- Interactive command-line interface.

## Tech Stack

| Layer | Technologies |
| --- | --- |
| Application | Java 25 |
| Messaging | RabbitMQ, AMQP |
| Concurrency | `synchronized`, `ConcurrentHashMap`, `Timer`, `TimerTask` |
| Serialization | Jackson |
| Build | Maven |
| Documentation | PlantUML, draw.io |

## Architecture

The system consists of three independently running agent types that communicate asynchronously through RabbitMQ using direct and fanout exchanges.

| Component | Responsibility |
| --- | --- |
| Client Agent | Sends requests and receives asynchronous responses. |
| Rental Agent | Tracks available buildings, coordinates requests and handles response timeouts. |
| Building Agent | Manages room capacity and reservations, and publishes heartbeat messages. |

### RabbitMQ Architecture

<!-- TODO: Export your original RabbitMQ architecture diagram from the report to doc/images/architecture.png, then uncomment the following line. -->
<!-- ![doc/img/rabbitmq-design.drawio.svg](doc/img/rabbitmq-design.drawio.svg) -->

### Reservation Flow

<!-- TODO: Add your original reservation sequence diagram to doc/images/reservation-flow.png, then uncomment the following line. -->
<!-- ![Reservation flow](doc/images/reservation-flow.png) -->

## Technical Highlights

- Message routing using exchanges, queues and routing keys.
- Heartbeat-based availability monitoring of independent building agents.
- Concurrent access to shared reservation state and scheduled timeout handling.
- JSON serialization and deserialization of messages using Jackson.

## Running the Application

The project requires JDK 25, Maven and a running RabbitMQ broker. Configure the broker connection in `src/main/resources/nl/saxion/paracomp/rabbitmq.properties` and run the `RentalAgent`, `BuildingAgent` and `ClientUI` entry points as separate processes.

Multiple building agents can run with different names to simulate a distributed environment.

## Documentation

- [Project report](doc/Report.pdf)
- [RabbitMQ design](src/main/resources/nl/saxion/paracomp/rabbitmq-design.drawio)
- [Building message flow](src/main/resources/nl/saxion/paracomp/buildingsFlow.puml)
- [Rental message flow](src/main/resources/nl/saxion/paracomp/rentalFlow.puml)

## Project Scope

An educational prototype focused on distributed systems, asynchronous messaging and concurrency. Reservation state is stored in memory.
