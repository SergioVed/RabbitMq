# Distributed Room Reservation System

A distributed room reservation system built with Java and RabbitMQ. Independent client, rental and building agents communicate asynchronously through a message broker to discover buildings, reserve rooms and manage reservations.

Developed as part of the Parallel Computing course at Saxion University of Applied Sciences.

![Java](https://img.shields.io/badge/Java-25-ED8B00?logo=openjdk&logoColor=white)
![RabbitMQ](https://img.shields.io/badge/RabbitMQ-AMQP-FF6600?logo=rabbitmq&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-Build-C71A36?logo=apachemaven&logoColor=white)

## Features

- Dynamic building discovery through periodic heartbeat messages.
- Room reservations with capacity checks and unique reservation IDs.
- Reservation confirmation and cancellation across independent building agents.
- Asynchronous request/response and publish/subscribe messaging.
- Timeout handling for unanswered reservation management requests.
- Synchronized reservation operations and concurrent timeout tracking.
- Interactive command-line interface.

## Tech stack

| Layer | Technologies |
| --- | --- |
| Application | Java 25 |
| Messaging | RabbitMQ, AMQP, direct and fanout exchanges |
| Concurrency | `synchronized`, `ConcurrentHashMap`, `Timer`, `TimerTask` |
| Serialization | Jackson |
| Build | Maven |
| Documentation | PlantUML, draw.io |

## Architecture

The application consists of three independently running agent types. All communication between agents is routed through RabbitMQ rather than direct connections.

```mermaid
flowchart LR
    C[Client Agent] <-->|Requests / responses| MQ[RabbitMQ]
    MQ <-->|Routing / coordination| R[Rental Agent]
    MQ <-->|Commands / heartbeats| B1[Building Agent 1]
    MQ <-->|Commands / heartbeats| B2[Building Agent 2]
```

| Component | Responsibility |
| --- | --- |
| Client Agent | Sends booking and building discovery requests and receives asynchronous responses. |
| Rental Agent | Tracks available buildings, routes requests and handles response timeouts. |
| Building Agent | Manages room capacity and reservations, and publishes heartbeat messages. |

### Reservation flow

```mermaid
sequenceDiagram
    participant C as Client Agent
    participant Q as RabbitMQ
    participant R as Rental Agent
    participant B as Building Agent
    C->>Q: Request reservation
    Q->>R: Deliver request
    R->>Q: Route to selected building
    Q->>B: Deliver booking command
    B->>B: Check capacity and create reservation
    B->>Q: Booking result
    Q->>R: Deliver result
    R->>Q: Forward response
    Q->>C: Reservation ID or error
```

Building agents publish heartbeats every three seconds. The rental agent uses heartbeat timestamps to track building availability. Direct exchanges route targeted requests and replies, while fanout exchanges broadcast heartbeats and reservation management commands.

## Running the application

The project requires JDK 25, Maven and a running RabbitMQ broker. Configure the broker connection in `src/main/resources/nl/saxion/paracomp/rabbitmq.properties` and run the following entry points as separate processes:

- `RentalAgent` — start the reservation coordinator.
- `BuildingAgent` — start one or more buildings with distinct names.
- `ClientUI` — interact with the reservation system through the console.

## Documentation

- [Project report](doc/Report.pdf)
- [RabbitMQ architecture](src/main/resources/nl/saxion/paracomp/rabbitmq-design.drawio)
- [Building message flow](src/main/resources/nl/saxion/paracomp/buildingsFlow.puml)
- [Rental message flow](src/main/resources/nl/saxion/paracomp/rentalFlow.puml)

## Project scope

This is an educational prototype focused on asynchronous messaging and concurrency. Reservation state is stored in memory and is lost when a building agent restarts.
