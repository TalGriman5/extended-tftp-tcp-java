# Extended TFTP Client & Server (TCP)

An extended Trivial File Transfer Protocol (TFTP) client and multi-client server implemented in **Java** using **Maven**, built on a **Thread-Per-Client (TPC)** architecture with a custom binary wire protocol and real-time broadcast notifications.

---

## Overview

This project implements a TCP-based extension of the TFTP protocol allowing multiple connected clients to log in, browse files, upload and download files in 512-byte data blocks, delete files, and receive real-time `BCAST` notifications when files are added to or removed from the server directory.

---

## Key Features & Architecture

- **Thread-Per-Client (TPC) Server:** Handles concurrent client connections using dedicated connection handlers and shared active-connection tracking (`Connections<T>`).
- **Bi-Directional Messaging (`BidiMessagingProtocol`):** Supports request/response flows as well as server-initiated notifications (`BCAST`) across logged-in clients.
- **Custom Binary Protocol & Codec (`TftpEncoderDecoder`):**
  - Big-endian encoding and decoding for 2-byte opcodes, block numbers, packet sizes, and error codes.
  - UTF-8 null-terminated strings (`0x00`) for usernames, filenames, and error messages.
  - Supports 10 packet types: `RRQ` (1), `WRQ` (2), `DATA` (3), `ACK` (4), `ERROR` (5), `DIRQ` (6), `LOGRQ` (7), `DELRQ` (8), `BCAST` (9), and `DISC` (10).
  - Block-based file transfer (up to 512 bytes per `DATA` block; transfers complete on a block smaller than 512 bytes).
- **Dual-Threaded Client:**
  - **Keyboard Thread:** Reads user commands from standard input, validates client-side preconditions, and sends protocol packets.
  - **Listening Thread:** Reads incoming packets from the socket, updates local files/state, prints responses/errors/`BCAST` events, and sends `ACK` packets.

---

## Project Structure

```text
.
├── client/
│   ├── pom.xml
│   └── src/main/java/bgu/spl/net/impl/tftp/TftpClient.java
└── server/
    ├── pom.xml
    ├── Files/
    └── src/main/java/bgu/spl/net/impl/tftp/TftpServer.java
```

---

## Build & Run

### Server
From the `server` directory:

```bash
mvn compile
mvn exec:java -Dexec.mainClass="bgu.spl.net.impl.tftp.TftpServer" -Dexec.args="7777"
```

### Client
From the `client` directory:

```bash
mvn compile
mvn exec:java -Dexec.mainClass="bgu.spl.net.impl.stomp.tftp.TftpClient" -Dexec.args="127.0.0.1 7777"
```

---

## Supported Client Commands

- `LOGRQ <Username>` — Log in with a unique username.
- `RRQ <Filename>` — Download a file from the server's `Files/` directory into the current working directory.
- `WRQ <Filename>` — Upload a local file from the current working directory to the server's `Files/` directory.
- `DIRQ` — List file names currently available in the server's `Files/` directory.
- `DELRQ <Filename>` — Delete a file from the server's `Files/` directory.
- `DISC` — Log out and disconnect cleanly after receiving `ACK 0`.

---

## Tech Stack

- **Language:** Java
- **Build Tool:** Maven
- **Networking & Concurrency:** Java Sockets, Multi-threading, Binary Protocol (Big-Endian, UTF-8)
