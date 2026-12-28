# JSON Database

**A concurrent, persistent JSON database built with Java.**

Originally developed as part of a Hyperskill graduation project, this repository continues its development independently, with a focus on software architecture, concurrent programming, software quality, protocol design and performance engineering.

---

## Overview

JSON Database is a lightweight client-server database that communicates over TCP and persists data in JSON format.

The project explores the design and implementation of a database application from the ground up, including its communication protocol, request lifecycle, concurrency mechanisms and storage architecture.

Independent development focuses on evaluating architectural alternatives, improving reliability through automated testing and exploring the performance characteristics of different storage strategies.

## Features

- Persistent, file-based JSON storage
- Concurrent request processing using a fixed thread pool
- Thread-safe database operations using read-write locks
- Length-prefixed TCP message framing
- UTF-8 encoding and multiline JSON support
- Command-line and file-based request input
- Strict JSON parsing and structural validation
- Server-side semantic request validation
- Orderly server shutdown
- Structured JSON error responses
- Automated unit, filesystem integration and concurrency testing
- Experimental verification of synchronization mechanisms

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 17 | Core application development |
| Gradle | Build, dependency and test management |
| Gson | JSON processing |
| JCommander | Command-line argument parsing |
| JUnit 6 | Automated software testing |
| Java Networking API | TCP communication |
| Java Concurrency API | Concurrent execution and synchronization |
| IntelliJ IDEA | Development, debugging and test execution |
| Git & GitHub | Version control and development workflow |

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
- **Execute Around Method** — Recurring resource management and execution infrastructure are encapsulated around supplied behaviour.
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

The read lock prevents readers from accessing the database while a mutation is in progress.

Synchronization protects operations performed through the shared database instance. Independent instances accessing the same file do not share these locks.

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

## Software Testing

Automated testing is an integral part of the project's independent development, providing a foundation for reliable refactoring, architectural experimentation and future performance improvements.

The test suite is implemented using JUnit 6 and executed through Gradle.

### Test Suite

| Test Class | Responsibility |
|---|---|
| `RequestPayloadParserTest` | JSON syntax, structural validation, supported fields and payload parsing |
| `RequestPayloadFactoryTest` | Semantic validation and command-specific field combinations |
| `DatabaseTest` | Initialization, database operations, state transitions and persistence |
| `DatabaseConcurrencyTest` | Concurrent consistency, synchronization and lost-update prevention |

### Testing Methodology

- Arrange–Act–Assert test organization
- Parameterized testing using `@ValueSource` and `@CsvSource`
- Exception and negative-input testing
- Isolated filesystem fixtures using `@TempDir` and `@BeforeEach`
- Independent preparation and verification of persisted database state
- Structural JSON comparisons rather than formatting-dependent string comparisons
- Regression testing and incremental test-driven development
- Behaviour-preserving refactoring

Database tests operate on temporary storage, preventing interference with application data and ensuring independence between test executions.

### Concurrency Testing

Concurrent workloads are coordinated using `ExecutorService`, `CountDownLatch` and `Future`.

The tests verify both deterministic final states and behavioural invariants under nondeterministic thread scheduling.

| Concurrent Workload | Verified Behaviour |
|---|---|
| SET + SET | No lost updates or missing entries |
| GET + SET | Readers observe only valid stored values |
| SET + DELETE | Concurrent mutations preserve the expected database state |
| GET + DELETE + SET | Consistency between key availability, returned status and data |

A reusable concurrent execution helper encapsulates task submission, start-gate synchronization, exception propagation, timeouts and executor cleanup.

This separates workload definitions from execution infrastructure and reduces the risk of errors within the tests themselves.

### Synchronization Experiments

To evaluate the effectiveness of the concurrency tests, synchronization mechanisms were deliberately disabled in controlled experiments.

| Experiment | Observed Result |
|---|---|
| Write lock removed | Concurrent write test failed with a `NullPointerException` |
| Read lock removed | Concurrent read-write test failed with a `NullPointerException` |
| Synchronization restored | Test suite passed |

The observed failures were consistent with threads accessing the database file during concurrent truncation and rewriting.

These experiments demonstrate that the tests can detect actual synchronization defects rather than merely confirm successful execution under normal conditions.

Passing concurrency tests provides empirical confidence in the synchronization strategy, but does not constitute a formal proof of thread safety.

### Running the Tests