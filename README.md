# CodeSync 🚀
### Enterprise-Grade Real-Time Collaborative IDE with Sandboxed Code Execution

[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.3-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Java](https://img.shields.io/badge/Java-21%20LTS-orange.svg)](https://www.oracle.com/java/)
[![React](https://img.shields.io/badge/React-18.3-blue.svg)](https://react.dev/)
[![TypeScript](https://img.shields.io/badge/TypeScript-5.7-blue.svg)](https://www.typescriptlang.org/)
[![Monaco Editor](https://img.shields.io/badge/Monaco%20Editor-0.52-informational.svg)](https://microsoft.github.io/monaco-editor/)
[![Yjs](https://img.shields.io/badge/CRDT-Yjs%2013-blueviolet.svg)](https://yjs.dev/)
[![Docker](https://img.shields.io/badge/Docker-Production%20Ready-2496ED.svg)](https://www.docker.com/)
[![CI](https://github.com/akarshitgupta78/CodeSync/actions/workflows/ci.yml/badge.svg)](https://github.com/akarshitgupta78/CodeSync/actions/workflows/ci.yml)
[![Live Demo](https://img.shields.io/badge/Live%20Demo-Render-46E3B7.svg?logo=render)](https://codesync-jst1.onrender.com)

> **🌐 Live Demo:** **[https://codesync-jst1.onrender.com](https://codesync-jst1.onrender.com)**  
> *(Hosted on Render's free tier — the frontend automatically pings both backend services on page load to wake them early; the very first request after 15 minutes of inactivity can still take ~30–60 seconds.)*

**CodeSync** is a cloud-native, real-time collaborative code editor and execution platform. It allows developers across the globe to write, review, and execute code simultaneously in a unified document with zero merge conflicts, sub-millisecond local latency, and sandboxed containerized code execution.

---

## 📑 Table of Contents
- [Application Screenshots](#-application-screenshots)
- [Key Features](#-key-features)
- [System Architecture](#-system-architecture)
- [Tech Stack](#-tech-stack)
- [Project Directory Structure](#-project-directory-structure)
- [Production Deployment (Docker Compose)](#-production-deployment-docker-compose)
- [Cloud Deployment (Render Blueprint)](#-cloud-deployment-render-blueprint)
- [Local Development Setup](#-local-development-setup)
- [API & WebSocket Specifications](#-api--websocket-specifications)
- [Sandbox Security Model](#-sandbox-security-model)
- [Testing, Benchmarks & CI](#-testing-benchmarks--ci)
- [Multi-User Collaboration Testing](#-multi-user-collaboration-testing)
- [License](#-license)

---

## 📸 Application Screenshots

### 1. Authentication & Onboarding
Clean, modern dual-column login and registration interface featuring an animated dynamic network mesh and typing code teaser.

![Sign In Screen](./docs/screenshots/login-auth.jpg)

### 2. Workspace Management Dashboard
Quick-start hub to create isolated rooms, join existing sessions via 6-character room codes or share links, and manage active workspaces.

![Workspace Dashboard](./docs/screenshots/dashboard-workspaces.png)

### 3. Collaborative Code Editor & Sandboxed Terminal Execution
Simultaneous multi-client code editing powered by Monaco Editor and Yjs CRDTs, with live collaborator presence indicators and an isolated Docker-backed execution terminal running scripts in real time.

![Collaborative Editor Room](./docs/screenshots/collaborative-editor.png)

---

## ⚡ Key Features

* **Conflict-Free Real-Time Editing:** Powered by **Yjs** CRDTs + **Monaco Editor** so concurrent edits merge deterministically on the client with zero merge conflicts.
* **Deterministic Hydration:** Loads persisted base snapshots and incremental delta logs from MongoDB via REST before activating the STOMP WebSocket sync handshake.
* **Cross-Platform & Mobile Input Support:** Enforces uniform `LF` (`\n`) line endings across desktop and mobile browsers, avoiding mobile IME double-newline issues.
* **JWT Auth & Instant Room Sharing:** Stateless 24-hour JWT authentication (with client-side expiration checks and automatic session cleanup) plus one-click room invite links.
* **Polyglot Persistence & Presence:** **PostgreSQL 16** for users, workspaces, and RBAC; **MongoDB 7** for CRDT binary snapshots and update logs; **Redis 7** for presence and cluster pub/sub.
* **Code Execution Engine:** Runs Python 3 and Node.js in isolated Docker containers (`--network none`, 256 MB RAM, 10s timeout) locally, with automatic timed subprocess fallback in environments without a Docker socket (e.g., Render).
* **Light / Dark Theme & IDE Controls:** Adaptive IDE themes, collapsible terminal output panel, plain room code display in the workspace navbar, and automatic background `/health` pings on page load for fast cloud wakeups.

---

## 🏛 System Architecture

```mermaid
flowchart TD
    subgraph Clients["Frontend Clients (React 18 + Monaco + Yjs)"]
        UserA["User A (Browser / Mobile)"]
        UserB["User B (Browser / Laptop)"]
    end

    subgraph Proxy["Nginx Reverse Proxy (:80)"]
        Nginx["Nginx Reverse Proxy<br/>(Static SPA, SSL, WS & API Gateway)"]
    end

    subgraph Core["Backend Core (Spring Boot :8082)"]
        Backend["Spring Boot Core Service<br/>(STOMP WebSocket Relay, Auth, CRDT Sync)"]
    end

    subgraph Broker["Clustering & Pub/Sub"]
        Redis[("Redis 7<br/>Active Presence & Pub/Sub Channel")]
    end

    subgraph Storage["Databases"]
        Postgres[("PostgreSQL 16<br/>Users, Workspaces, RBAC")]
        Mongo[("MongoDB 7<br/>CRDT Snapshots & Update Logs")]
    end

    subgraph Sandbox["Execution Engine (:8081)"]
        Worker["Docker Execution Orchestrator<br/>(Spring Boot + docker-java API)"]
        Container["Ephemeral Sandbox Container<br/>(Memory: 256MB, Net: None, Timeout: 10s)"]
    end

    %% Client to Nginx
    UserA -->|"HTTP & WebSockets"| Nginx
    UserB -->|"HTTP & WebSockets"| Nginx

    %% Nginx Routing
    Nginx -->|"Proxy /ws (STOMP WebSockets)"| Backend
    Nginx -->|"Proxy /api (Auth & Workspaces)"| Backend
    Nginx -->|"Proxy /api/execute"| Worker

    %% Backend Integrations
    Backend -->|"Pub/Sub Events"| Redis
    Redis -->|"Broadcast Sync"| Backend
    Backend -->|"Spring Data JPA"| Postgres
    Backend -->|"Spring Data Mongo"| Mongo

    %% Sandbox Execution
    Worker -->|"Spins up container"| Container
    Container -->|"Streams stdout & stderr"| Worker
    Worker -->|"Returns Execution Result"| Nginx
```

---

## 🛠 Tech Stack

| Domain | Technology | Description |
| :--- | :--- | :--- |
| **Frontend** | React 18, TypeScript, Vite | Fast, typed, modular single-page application |
| **Editor** | Monaco Editor (`@monaco-editor/react`) | VS Code's editor engine embedded in the browser |
| **CRDT Engine** | Yjs, `y-monaco`, `y-protocols` | Client-side mathematical conflict-free replication |
| **UI Styling** | Tailwind CSS, Lucide Icons | Responsive, sleek dark/light theme IDE interface |
| **Backend Core** | Spring Boot 3.4.x, Java 21 LTS | REST endpoints, WebSocket STOMP broker, Spring Security |
| **Real-time Protocol** | Spring WebSocket, STOMP, SockJS | Bi-directional streaming for deltas and presence |
| **Authentication** | Spring Security 6, JJWT (HMAC-SHA256) | Stateless token-based auth with auto-join room links |
| **Relational Data** | PostgreSQL 16, Spring Data JPA | Users, workspaces, and role memberships |
| **CRDT Data Store** | MongoDB 7, Spring Data MongoDB | Binary snapshots (`Uint8Array`) and pruned audit logs |
| **Clustering Broker**| Redis 7, Spring Data Redis | In-memory cache and cluster pub/sub backplane |
| **Execution Engine** | Spring Boot, `docker-java` SDK | Sandboxed Docker runner with process fallback |
| **Reverse Proxy** | Nginx (Alpine) | Unified routing for SPA, API, and WebSockets |

---

## 📂 Project Directory Structure

```
CodeSync/
├── .github/workflows/ci.yml      # GitHub Actions CI (backend, execution-engine, frontend)
├── docker-compose.yml            # Complete 6-service production orchestration
├── render.yaml                   # Render Blueprint (Static Site + Docker Web Services)
├── .env.example                  # Environment configuration template
│
├── docs/                         # Project documentation assets
│   └── screenshots/              # UI walkthrough screenshots
│       ├── collaborative-editor.png
│       ├── dashboard-workspaces.png
│       └── login-auth.jpg
│
├── frontend/                     # React 18 + TypeScript + Tailwind CSS UI
│   ├── Dockerfile                # Multi-stage non-root build (Node 20 -> Nginx Alpine :8080)
│   ├── nginx.conf                # Reverse proxy for static assets, /api, and /ws
│   ├── src/
│   │   ├── assets/               # Light/Dark themes and styling
│   │   ├── components/           # auth/, editor/, workspace/, common/
│   │   ├── config/env.ts         # Environment-driven API, WS, and execution URLs
│   │   ├── context/              # AuthContext & ThemeContext
│   │   ├── hooks/                # useYjsProvider, useBackendWarmup
│   │   ├── utils/                # binary.ts, jwt.ts
│   │   ├── services/             # Axios API services (api, auth, workspace)
│   │   ├── pages/                # Dashboard, EditorRoom, Login, Register
│   │   ├── App.tsx               # Routing, auth guard, and service warm-up
│   │   └── main.tsx              # React DOM entrypoint
│   └── package.json
│
├── backend-core/                 # Main Spring Boot 3.4.3 Application (Port 8082)
│   ├── Dockerfile                # Multi-stage non-root build (Temurin 21)
│   ├── src/main/java/com/editor/core/
│   │   ├── config/               # WebSocketConfig, SecurityConfig, RedisConfig, GlobalExceptionHandler
│   │   ├── controller/           # AuthController, WorkspaceController
│   │   ├── websocket/            # DocumentSyncHandler, WebSocketEventListener
│   │   ├── service/              # AuthService, WorkspaceService, DocumentSyncService
│   │   ├── repository/           # PostgreSQL JPA & MongoDB Repositories
│   │   ├── model/                # JPA entities & Mongo Documents
│   │   ├── dto/                  # Request & response payloads
│   │   └── security/             # JwtTokenProvider, JwtAuthenticationFilter
│   ├── src/main/resources/
│   │   └── application.yml       # PostgreSQL, MongoDB, Redis, JWT, and PORT config
│   └── src/test/java/            # JUnit 5 unit tests & STOMP WebSocket benchmark
│
├── execution-engine/             # Code Runner Service (Port 8081)
│   ├── Dockerfile                # Non-root container build with Docker CLI, Python 3, Node.js
│   ├── src/main/java/com/editor/execution/
│   │   ├── config/               # DockerClientConfig (docker-java SDK)
│   │   ├── controller/           # /api/execute & /api/execute/health endpoints
│   │   ├── service/              # DockerExecutionService (Docker + timed subprocess fallback)
│   │   └── dto/                  # ExecutionRequest & ExecutionResult
│   ├── src/main/resources/
│   │   └── application.yml       # Dynamic PORT, memory limits, timeout quotas
│   └── src/test/java/            # JUnit 5 unit tests & parallel execution benchmark
│
└── infrastructure/               # Database initialization scripts
    └── init-scripts/             
        ├── postgres-init.sql     # users, workspaces, and workspace_members
        └── mongo-init.js         # documents & update logs collections
```

---

## 🐳 Production Deployment (Docker Compose)

Deploy the entire CodeSync stack (Frontend, Backend, Execution Engine, PostgreSQL, MongoDB, Redis) in **one command**.

### 1. Configure Environment Variables
```bash
cp .env.example .env
```
Edit `.env` and set your production secrets:
```env
POSTGRES_DB=codesync
POSTGRES_USER=postgres
POSTGRES_PASSWORD=your_secure_postgres_password_here
JWT_SECRET=your_32_byte_random_hex_secret_here
```

### 2. Launch All Services
```bash
docker compose up -d --build
```

### 3. Verify Container Health
```bash
docker compose ps
```
Open **`http://localhost`** (or your server's public IP) in your browser!

---

## ☁️ Cloud Deployment (Render Blueprint)

CodeSync includes a [render.yaml](./render.yaml) Blueprint configured for **Singapore** (`region: singapore`) alongside Neon PostgreSQL, MongoDB Atlas, and Render Key Value (Redis):

- **`codesync`** — Static Site (`frontend/`)
- **`codesync-backend-core`** — Docker Web Service (`backend-core/`, health check `/api/auth/health`)
- **`codesync-execution-engine`** — Docker Web Service (`execution-engine/`, health check `/api/execute/health`)

### Required Environment Variables
- **`codesync-backend-core`**:
  - `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` *(PostgreSQL / Neon)*
  - `SPRING_DATA_MONGODB_URI` *(MongoDB Atlas)*
  - `SPRING_DATA_REDIS_URL` *(Render Key Value / Redis)*
  - `JWT_SECRET` *(auto-generated by Render)*
  - `JPA_DDL_AUTO` *(`update` on first deploy to create tables, `none` afterwards for faster cold starts)*
- **`codesync`** (Static Site):
  - `VITE_BACKEND_URL` and `VITE_EXECUTION_URL` pointing to the public `https://*.onrender.com` URLs of `codesync-backend-core` and `codesync-execution-engine`.

Live instance: **[https://codesync-jst1.onrender.com](https://codesync-jst1.onrender.com)**

---

## 💻 Local Development Setup

If you prefer to run services individually without containerizing the backends:

### Step 1: Start Database Infrastructure
```bash
cd infrastructure
docker compose up -d
```

### Step 2: Run the Collaboration Backend (`backend-core`)
```bash
cd backend-core
.\mvnw.cmd spring-boot:run
```
*Backend runs on `http://localhost:8082`.*

### Step 3: Run the Code Execution Engine (`execution-engine`)
```bash
cd execution-engine
.\mvnw.cmd spring-boot:run
```
*Execution engine runs on `http://localhost:8081`.*

### Step 4: Run the Frontend Client (`frontend`)
```bash
cd frontend
npm install
npm run dev
```
Open **[http://localhost:3000](http://localhost:3000)** in your browser!

---

## 📡 API & WebSocket Specifications

### REST Endpoints

#### Authentication (`/api/auth`)
| Method | Endpoint | Description | Auth Required |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/auth/health` | Health check & cold-start warm-up | No |
| `POST` | `/api/auth/register` | Create a new user account | No |
| `POST` | `/api/auth/login` | Authenticate and receive JWT token | No |
| `GET` | `/api/auth/me` | Fetch details of the authenticated user | Yes |

#### Workspaces (`/api/workspaces`)
| Method | Endpoint | Description | Auth Required |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/workspaces` | Get all accessible workspaces | Yes |
| `POST` | `/api/workspaces` | Create a new collaborative room | Yes |
| `GET` | `/api/workspaces/{id}` | Get workspace details (auto-joins as collaborator) | Yes |
| `DELETE` | `/api/workspaces/{id}` | Delete workspace and associated documents (Admin only) | Yes |
| `GET` | `/api/workspaces/{id}/snapshot` | Fetch initial state: base snapshot + trailing updates | Yes |
| `POST` | `/api/workspaces/{id}/snapshot` | Store periodic merged CRDT snapshot (rejects empty writes) | Yes |

#### Remote Code Execution (`/api/execute`)
| Method | Endpoint | Payload | Response |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/execute/health` | — | `"Execution Engine is running on port 8081"` |
| `POST` | `/api/execute` | `{ "language": "python", "code": "print('hello')" }` | `{ "stdout": "hello\n", "exitCode": 0, "executionTimeMs": 120 }` |

### STOMP WebSocket Topics

* **Client Send Destinations:**
  * `/app/workspace/{workspaceId}/sync`: Sends binary base64-encoded Yjs updates and `sync-step-1` catch-up requests.
  * `/app/workspace/{workspaceId}/awareness`: Broadcasts Yjs awareness states (presence, typing selection ranges).
  * `/app/workspace/{workspaceId}/cursor`: Broadcasts live cursor position `(line, column)`.
  * `/app/workspace/{workspaceId}/join`: Announces collaborator presence in the room.
* **Client Subscription Destinations:**
  * `/topic/workspace/{workspaceId}/sync`: Receives peer CRDT deltas and `sync-step-2` diff responses.
  * `/topic/workspace/{workspaceId}/awareness`: Receives peer Yjs awareness states.
  * `/topic/workspace/{workspaceId}/presence`: Receives deduplicated active users list.
  * `/topic/workspace/{workspaceId}/cursor`: Receives peer live cursor highlights.

---

## 🛡 Sandbox Security Model

When running with a Docker socket (local / self-hosted Docker Compose), `execution-engine` runs each execution inside an ephemeral container:
1. **No Network Access:** `networkMode("none")` prevents outbound requests and internal network probing.
2. **Memory & Swap Caps:** Capped at **256 MB** memory and **256 MB** swap.
3. **Strict Timeout:** Terminates executions exceeding **10 seconds**.
4. **Auto-Cleanup:** Ephemeral containers are removed automatically (`withAutoRemove(true)`).

*(In cloud hosts without a Docker socket, such as Render, it automatically falls back to a 10-second timed local subprocess for Python 3 and Node.js.)*

---

## 🧪 Testing, Benchmarks & CI

GitHub Actions ([.github/workflows/ci.yml](./.github/workflows/ci.yml)) runs all backend tests, execution engine tests, and the frontend production build on every push and pull request to `main`.

### Run Locally
```powershell
# Backend Core (14 JUnit 5 tests)
cd backend-core; .\mvnw.cmd test

# Execution Engine (6 JUnit 5 tests)
cd execution-engine; .\mvnw.cmd test

# Frontend (TypeScript check + Vite build)
cd frontend; npm run build
```

### Observed Local Benchmarks
| Benchmark | Conditions | Result |
| :--- | :--- | :--- |
| **STOMP Fan-Out** (`WebSocketSyncBenchmarkTest`) | 60 concurrent clients sending simultaneously (`3,600` broadcasts, mocked persistence) | 100% delivered (`3,600/3,600`), avg `323.21 ms`, p95 `501.85 ms`, max `541.79 ms` |
| **Parallel Code Execution** (`ExecutionBenchmarkTest`) | 16 concurrent Python 3 & Node.js runs (local subprocess fallback) | `16/16` succeeded, wall time `334 ms`, `47.90` exec/s, avg `254.3 ms`, p95 `322 ms` |

---

## 👥 Multi-User Collaboration Testing

1. Open **[https://codesync-jst1.onrender.com](https://codesync-jst1.onrender.com)** (or [http://localhost:3000](http://localhost:3000) locally) in two separate browsers/incognito sessions.
2. Register `alice` in session 1, create a workspace, and click **Share Room** to copy the room link.
3. Register `bob` in session 2 and open the room link—edits, live presence, and code execution sync in real time.

---

## 📄 License
This project is open-source and available under the **MIT License**.
