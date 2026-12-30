# Project Implementation Summary

This document outlines what was implemented in each project in `CSC138_Computer_Network_Fundamentals`, listing the methods written and what they achieve alongside the provided starter infrastructure.

## Summary Overview

| Project | Target File(s) | Implemented Scope | Provided Infrastructure |
|---|---|---|---|
| **Project 0** — TCP Echo Client/Server (Tutorial) | `EchoServer.java`, `EchoClient.java` | Tutorial project implementing a single-threaded TCP echo server and matching interactive client. | N/A (tutorial walkthrough). |
| **Project 1** — Model Access Gateway | `Gateway.java`, `TutorialClients/` | `writeResponse()`, `readLine()`, `readRequest()`, `currentWindow()`, `lookupTier()`, `increment()`, `serve()`, plus standalone protocol test clients. | `main()`, `readBackendLine()`, `writeSafely()`, 4-arg `writeResponse()`, `GatewayConfig`, `FakeLLMClient`, `start.sh`, and backend services under `Project1/services/`. |
| **Project 2** — Reliable Transport Protocol (Sender) | `sender.java` | `sendStep()`, `fillWindow()`, `handleAck()`, `handleAdvancingAck()`, `handleDuplicateAck()`, `handleTimeout()`, `applyAckCredits()`, and `updateRtt()`, plus binary test inputs. | Argument parsing, segmentation/MD5, locking & thread loops (`run()`, `runSendLoop()`, `runAckReader()`), I/O helpers (`transmitFirst()`, `retransmit()`), event logging, `receiver.java`, `proxy.java`, and `test-transfer.sh`. |
| **Project 3** — Control Plane Engine (CPE) | `cpe.java` | `RoutingController.handle()` and `ForwardingTableBuilder.build()`. | TCP/JSON server (`main()`, `serve()`, `readLine()`), `TopologyGraph`, `DijkstraSolver`, `ForwardingStore`, record types, `Fields`, `Json`, `ForwardingTests.java`, and `TopologySimulator.py`. |
| **Project 4** — Edge API Security Policy Engine | `EdgePolicy.java` | `allowRateLimit()`, `checkAuthAndBola()`, `validateSchema()`, and `evaluate()`. | `TokenInfo`, `TokenBucket`, bucket/token maps, `configureBucket()`, `registerToken()`, `Main.java`, `Makefile`, and trace files under `Project4/test_tr/`. |

---

## Project 0: TCP Echo Client & Server (Tutorial)

Project 0 was a tutorial project demonstrating basic TCP socket programming in Java with a single-threaded echo server and matching interactive client.

- `EchoServer.java` listens on port `8080` by default (or a port from `args[0]`), accepts client connections sequentially, reads lines over TCP, echoes each message back prefixed with `[ECHO]: `, and closes the connection on `"exit"` (case-insensitive) or disconnect.
- `EchoClient.java` connects to `localhost:8080` by default (or a host and port from `args[0]` and `args[1]`), reads lines from the terminal, sends each line to the server, prints the echoed response, and closes cleanly on `"exit"` (case-insensitive) or end-of-input.

---

## Project 1: Model Access Gateway

A concurrent Java 21 HTTP/1.1 gateway that meters plain-text chat requests using RFC 868 Time, WHOIS, and Redis (RESP2) before forwarding approved queries to the supplied local fLLM service.

### Implemented Methods (`Gateway.java`)

- `writeResponse()` frames a valid HTTP/1.1 response with correct byte-counted `Content-Length`, CRLF line endings, optional extra headers, and UTF-8 body encoding.
- `readLine()` reads one CRLF-terminated line from a byte stream, rejects bare LF, tracks cumulative consumption, and enforces the header size limit.
- `readRequest()` composes line reads into a complete HTTP parser: request line, case-insensitive header map, required header validation, and exact body read by `Content-Length`.
- `currentWindow()` queries the RFC 868 Time service over TCP, reads four big-endian bytes as an unsigned seconds-since-1900 integer, and computes the current 60-second rate-limit window.
- `lookupTier()` queries the WHOIS service over TCP within an 8,192-byte response limit, maps unknown callers (`"No such domain:"`) to `DEFAULT`, and parses the caller's tier (`DEFAULT` or `REGISTERED`).
- `increment()` sends an atomic RESP2 `INCR` command to Redis over TCP, reads the integer reply via `readBackendLine()`, and returns the caller's attempt number for the current window.
- `serve()` orchestrates request handling end-to-end: validates route and method (`404`/`405`), fetches the Time window, runs WHOIS and Redis concurrently via virtual threads with cancellation on failure, enforces tier limits (`3` default, `10` registered, returning `429` when exceeded), and forwards approved queries to the fLLM for a `200` response.

**Additional files written:**
- `Project1/TutorialClients/` (`TimeClient.java`, `WhoIsClient.java`, `RedisClient.java`): standalone client prototypes for testing each backend protocol individually.

### Provided Infrastructure
- `Gateway.java` scaffolding: `main()`, virtual-thread executors, shutdown hook, `readBackendLine()`, `writeSafely()`, 4-arg `writeResponse()`, `printUsage()`, `environmentPort()`, `Tier`, `GatewayConfig`, `IncomingRequest`, `RequestException`, and `FakeLLMClient`.
- Backend services in `Project1/services/` (`TimeServer.java`, `WhoisServer.java`, `registry/*`, `RedisRespServer.java`, `fllm/eliza-provider.jar`), `start.sh`, `README.md`, and `PROMPT.md`.

---

## Project 2: Reliable Transport Protocol (`sender.java`)

A UDP-based reliable file transfer sender using cumulative ACKs, Go-Back-N retransmission, a single DATA timer, Karn-filtered Jacobson/Karels RTT/RTO estimation, and TCP-like congestion control.

### Implemented Methods (`sender.java`)

- `sendStep()` drives each send-loop tick: fills available window space, checks the single DATA timer for expiration, triggers timeout recovery and refills when expired, and returns a bounded `1..10` ms poll interval.
- `fillWindow()` sends new segments within `min(cwnd, maxWindow)` using `transmitFirst()`, advances `nextSeqNum` once per segment, and starts the single timer only when the flight transitions from empty to non-empty.
- `handleAck()` classifies incoming ACKs as advancing (`ack >= base`), duplicate (`ack == base - 1` with data in flight), or stale/impossible (ignored).
- `handleAdvancingAck()` advances `base`, resets duplicate/fast-retransmit state, samples RTT only for never-retransmitted segments (Karn's rule), updates congestion credits, restarts or stops the timer, and logs ACK/RTT/CWND events.
- `handleDuplicateAck()` tracks consecutive duplicate ACKs and, on the third duplicate for a given `base`, halves `ssthresh`, resets `cwnd` to `1`, fast-retransmits `base` once, restarts the timer, and logs the event.
- `handleTimeout()` doubles the bounded RTO, halves `ssthresh`, resets `cwnd` and duplicate state, retransmits all outstanding segments in ascending order, restarts the timer, and logs timeout and CWND events.
- `applyAckCredits()` updates `cwnd` per newly acknowledged segment using slow start below `ssthresh` and full-window additive increase in congestion avoidance, capped at `maxWindow`.
- `updateRtt()` initializes RTT state on the first sample, updates smoothed RTT and deviation using Jacobson/Karels EWMA, clamps `RTO = estimated + 4 * deviation` within bounds, records stats, and logs the sample.

**Additional files written:**
- Binary test fixtures: `project2/short.bin` (777 B), `project2/medium.bin` (8,000 B), and `project2/long.bin` (48,000 B).

### Provided Infrastructure
- `sender.java` scaffolding: CLI parsing, segmentation and Base64 encoding, MD5 checksums, `BEGIN`/`END` control messages, locking and thread loops (`run()`, `runSendLoop()`, `runAckReader()`, `shutdownAckReader()`), I/O helpers (`transmitFirst()`, `retransmit()`), and log formatting helpers.
- `receiver.java`, `proxy.java`, and `test-transfer.sh`.

---

## Project 3: Control Plane Engine (`cpe.java`)

A centralized link-state routing controller that accepts JSON-over-TCP topology events, computes shortest paths via the supplied Dijkstra solver, and atomically publishes immutable forwarding tables.

### Implemented Methods (`cpe.java`)

- `RoutingController.handle()` serializes topology event processing (`INIT` once; `LINK_UP`/`LINK_DOWN` after initialization), updates the graph, takes one `GraphSnapshot`, computes and builds forwarding tables for every router root, increments `generation`, atomically publishes a complete `ForwardingSnapshot`, and returns a timestamped `AuditRecord`.
- `ForwardingTableBuilder.build()` constructs a fresh unmodifiable forwarding table covering all known destinations in the snapshot, setting self to `(source, 0L, true)`, unreachable nodes to `RouteEntry.unreachable()`, and reachable destinations to their first hop and total cost by walking predecessor chains back to `source`.

### Provided Infrastructure
- `cpe.java` runtime infrastructure: TCP listener and virtual-thread handler (`main()`, `serve()`, `readLine()`), event records (`TopologyEvent`, `InitialTopology`, `LinkChange`, `Link`), `GraphSnapshot`, `TopologyGraph`, `DijkstraSolver`, `ShortestPathResult`, `RouteEntry`, `ForwardingSnapshot`, `ForwardingStore`, `AuditRecord`, `Fields`, and the `Json` codec.
- Test harnesses: `ForwardingTests.java` and `TopologySimulator.py`.

---

## Project 4: Edge API Security Policy Engine (`EdgePolicy.java`)

A four-stage defense-in-depth API security policy evaluator tested against request trace files via `Main.java` and `Makefile`.

### Implemented Methods (`EdgePolicy.java`)

- `allowRateLimit()` implements a per-IP token-bucket rate limiter that initializes new IP buckets at capacity, refills tokens proportionally to elapsed time up to capacity, and consumes one token per allowed request.
- `checkAuthAndBola()` authenticates bearer tokens, validates `/users/<owner>` and `/orders/<owner>` routes, and enforces BOLA ownership checks so only the resource owner or an `admin` is authorized.
- `validateSchema()` enforces positive-allowlist request validation: empty/`-` bodies for `GET`, and semicolon-separated `item` and `amount` fields with strict character and range constraints for `POST /orders/...`.
- `evaluate()` executes the defense-in-depth pipeline in order and short-circuits on failure: rate limit (`429`), authentication (`401`), authorization/route (`403`), schema validation (`400`), and allow (`200`) with the authenticated `userId`.

### Provided Infrastructure
- `EdgePolicy.java` scaffolding: `TokenInfo`, `TokenBucket`, bucket/token maps, `configureBucket()`, and `registerToken()`.
- `Main.java`, `Makefile`, `README.md`, and trace files under `Project4/test_tr/` (`clean.trace`, `ratelimit.trace`, `bola.trace`, `schema.trace`, `mixed.trace`).
