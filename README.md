# JSON Database

**A concurrent, persistent JSON database built with Java.**

Originally developed as part of a Hyperskill graduation project, this repository continues its development independently, with a focus on software architecture, concurrent programming, protocol design and performance engineering.

---

## Overview

JSON Database is a lightweight client-server database that communicates over TCP and persists data in JSON format.

The project explores the design and implementation of a database application from the ground up, including its communication protocol, request lifecycle, concurrency mechanisms and storage architecture.

Independent development focuses on evaluating architectural alternatives, improving reliability and exploring the performance characteristics of different storage strategies.

## Features

- Persistent, file-based JSON storage
- Concurrent request processing using a fixed thread pool
- Thread-safe database operations using read-write locks
- Length-prefixed TCP message framing
- UTF-8 encoding and multiline JSON support
- Command-line and file-based request input
- Strict JSON parsing and structural validation
- Server-side semantic request validation
- Graceful server shutdown
- Structured JSON error responses

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 17 | Core application development |
| Gradle | Build and dependency management |
| Gson | JSON processing |
| JCommander | Command-line argument parsing |
| Java Networking API | TCP communication |
| Java Concurrency API | Concurrent request processing and synchronization |

## Architecture

The application is organized into four primary packages, each with a distinct responsibility.

| Package | Responsibility |
|---|---|
| `client` | Command-line parsing and JSON request construction |
| `network` | TCP communication, message framing and encoding |
| `protocol` | Request parsing, validation and protocol representation |
| `server` | Concurrent request execution and persistent storage |

### Request Lifecycle

```text
              CLIENT
                |
        CommandLineArguments
                |
         RequestJsonBuilder
                |
         SocketConnection
                |
============ TCP/IP ============
                |
         SocketConnection
                |
              SERVER
                |
          ClientHandler
                |
       RequestPayloadParser
                |
      RequestPayloadFactory
                |
      RequestCommandFactory
                |
         RequestHandler
                |
            Database
                |
            db.json
```

### Design Principles

The architecture emphasizes separation of concerns, encapsulation and controlled responsibility boundaries.

- **Command Pattern** — Database operations are represented as independent executable commands.
- **Thin Client** — The client constructs and transports requests, while the server remains responsible for enforcing the protocol.
- **Factory Pattern** — Request payloads and executable commands are constructed through dedicated factories.
- **Encapsulation** — Networking, validation and storage implementation details are isolated behind well-defined interfaces.
- **Functional Abstraction** — Shared database mutation logic is encapsulated using functional interfaces.
- **Callbacks** — Server shutdown behaviour is supplied to client handlers without exposing the server socket directly.

These design choices allow individual components to evolve without requiring substantial changes to the surrounding application.

## Concurrency Model

The server delegates incoming client connections to a fixed-size thread pool using `ExecutorService`.

All workers share a single database instance, protected by a `ReentrantReadWriteLock`.

| Operation | Lock | Behaviour |
|---|---|---|
| GET | Read lock | Multiple concurrent readers |
| SET | Write lock | Exclusive database access |
| DELETE | Write lock | Exclusive database access |

Database mutations acquire the write lock for the entire read-modify-write operation, preventing competing workers from overwriting each other's changes.

During shutdown, the server stops accepting new connections and allows previously submitted tasks to complete.

## Communication Protocol

The application uses a length-prefixed binary wire protocol with UTF-8 encoded JSON payloads.

```text
+----------------------+---------------------------+
|    Payload Length    |       JSON Payload        |
|       4 bytes        |          N bytes          |
+----------------------+---------------------------+
```

- Four-byte, big-endian length header
- UTF-8 encoded payload
- Maximum message size of 1 MiB
- Message length validation before receive-buffer allocation

Unlike newline-delimited framing, this approach separates message boundaries from text formatting, allowing multiline JSON and multibyte characters to be transmitted reliably.

The framing implementation is encapsulated within `SocketConnection`, keeping the application logic independent of the wire format.

## Getting Started

### Prerequisites

- Java Development Kit (JDK) 17
- Git

The Gradle wrapper is included in the repository. A separate Gradle installation is not required.

### Build

From the repository root:

```bash
./gradlew build
```

On Windows:

```powershell
.\gradlew.bat build
```

### Start the Server

Run the following main class using IntelliJ IDEA or another Java IDE:

```text
server.Main
```

The server listens on port `8080`.

The database file is automatically initialized at:

```text
data/db.json
```

### Run the Client

Run:

```text
client.Main
```

Supply the desired request through the program arguments.

Both the client and server should use the repository root as their working directory.

## Supported Operations

| Operation | Program arguments |
|---|---|
| SET | `-t set -k language -v Java` |
| GET | `-t get -k language` |
| DELETE | `-t delete -k language` |
| EXIT | `-t exit` |
| File input | `-in set.json` |

### JSON Requests

Requests can also be supplied through JSON files located in:

```text
data/requests/
```

Example SET request:

```json
{
    "type": "set",
    "key": "language",
    "value": "Java"
}
```

Successful response:

```json
{
    "response": "OK"
}
```

Example GET request:

```json
{
    "type": "get",
    "key": "language"
}
```

Response:

```json
{
    "response": "OK",
    "value": "Java"
}
```

Invalid requests receive structured error responses:

```json
{
    "response": "ERROR",
    "reason": "No such key"
}
```

## Project Structure

```text
json-database/
├── src/
│   ├── main/
│   │   └── java/
│   │       ├── client/
│   │       ├── network/
│   │       ├── protocol/
│   │       └── server/
│   │           ├── database/
│   │           └── request/
│   └── test/
├── data/
│   └── requests/
├── gradle/
├── build.gradle
├── settings.gradle
├── gradlew
└── README.md
```

Runtime-generated database contents are excluded from version control.

## Development Roadmap

### Foundation

- [x] TCP client-server architecture
- [x] Persistent JSON storage
- [x] Concurrent request processing
- [x] Read-write synchronization
- [x] Strict protocol validation
- [x] Graceful server shutdown
- [x] Standalone Gradle environment
- [x] Length-prefixed message framing

### Reliability and Functionality

- [ ] Automated unit testing with JUnit
- [ ] Client-server integration testing
- [ ] Concurrent workload and synchronization testing
- [ ] Nested JSON keys and complex values
- [ ] Improved persistence and failure recovery
- [ ] Socket timeouts and connection lifecycle improvements
- [ ] Continuous integration with GitHub Actions

### Performance Engineering

- [ ] Introduce interchangeable storage engines
- [ ] Explore in-memory storage with persistent backing
- [ ] Investigate alternative state management and rollback strategies
- [ ] Benchmark implementations using JMH
- [ ] Analyse throughput, latency and lock contention
- [ ] Evaluate memory consumption and I/O overhead

### Deployment and Documentation

- [ ] Docker containerization
- [ ] Dedicated Gradle execution tasks
- [ ] Architecture documentation
- [ ] Architecture Decision Records (ADRs)
- [ ] Benchmark results and technical analysis

## Current Scope

The current implementation supports string-based keys and values and processes one request per client connection.

The file-based storage engine prioritizes simplicity and correctness over performance. Alternative storage architectures will be explored and evaluated through automated testing and reproducible benchmarks.

## Engineering Philosophy

This project is an ongoing exploration of software engineering beyond functional correctness.

Architectural decisions are driven by maintainability, reliability and measurable trade-offs rather than complexity for its own sake.

Significant improvements are developed incrementally through feature branches, focused commits and pull requests. Architecture Decision Records will document the reasoning, alternatives and consequences behind important design decisions.

The objective is not simply to build a working database, but to understand how its design choices influence correctness, extensibility and performance.
