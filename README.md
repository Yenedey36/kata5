# Kata 5 — Load Balancing and Dynamic Service Discovery with NGINX and Consul

Distributed book catalog system exposing two API versions (`v1` and `v2`) behind **NGINX**, using **Consul DNS SRV** for dynamic replica discovery without reloading the load balancer configuration when instances join or leave.

## Video

**Video:** [Video](https://drive.google.com/file/d/1ZaFArQi18efVeT7Jf6DgIA-5Q6SYwRHX/view?usp=sharing)

## Architecture and Design

The project follows a Ports and Adapters (Hexagonal) architecture:

- **Domain (`domain`)**: `Book` model and business logic (`BookService`) with no framework dependencies.
- **Ports (`ports`)**: `BookRepository` and `ServiceRegistry` interfaces.
- **Adapters (`adapters`)**: in-memory repository (`InMemoryBookRepository`), version-specific DTOs (`BookV1Dto` and `BookV2Dto`), HTTP API built with Javalin (`CatalogHttpAdapter`), and Consul registration/deregistration (`ConsulServiceRegistry`).
- **Server entry point**: `CatalogServerMain`, which starts a parameterized replica (`v1`/`v2`, `nodeId`, and port), registers it in Consul, and deregisters it via a shutdown hook on exit.
- **Verification client (`client`)**: `LoadBalancerClientMain`, which sends batches of requests through NGINX and reports replica distribution using the `X-Node` response header.

## Network Topology and Ports

| Component | Address / Port | Role |
| :--- | :--- | :--- |
| NGINX | `127.0.0.1:8080` | HTTP load balancer with two upstreams (`catalog_v1`, `catalog_v2`) |
| Consul HTTP / UI | `127.0.0.1:8500` | Service registry, health checks, and web UI |
| Consul DNS | `127.0.0.1:8600` | DNS SRV resolver queried by NGINX (`valid=2s`) |
| `catalog-v1` replicas | `127.0.0.1:8081`, `8082` (+ `8083` for scale-up test) | API v1 (`id`, `title`, `author`) |
| `catalog-v2` replicas | `127.0.0.1:8091`, `8092` | API v2 (`id`, `title`, `author`, `year`, `available`) |

## Endpoints and Headers

- `GET /api/v1/books` and `GET /api/v1/books/{id}` → routed to the `catalog_v1` upstream (`service=catalog-v1`).
- `GET /api/v2/books` and `GET /api/v2/books/{id}` → routed to the `catalog_v2` upstream (`service=catalog-v2`).
- `GET /health` (per replica) → polled by Consul every `2s` (`Timeout: 1s`).
- Every response includes `X-Node` (replica identifier) and `X-Api-Version` (`v1` or `v2`) headers.

## Requirements and Tested Versions

- **Java**: OpenJDK 24
- **Maven**: 3.9+ (or IntelliJ's bundled Maven)
- **Consul**: v2.1.1 (compatible with Consul 1.20+)
- **NGINX (Open Source)**: 1.27.3 or later (tested with **NGINX 1.30.9**; required for the `resolve` and `service=` directives in `upstream`)

## Build and Deployment (Native Windows)

### 1. Compile and Package the Project

```bash
mvn clean package
```

Generates the executable fat JAR `target/kata5-server.jar` with all dependencies bundled via `maven-shade-plugin`.

### 2. Start Consul in Development Mode

```bash
consul agent -dev
```

The Consul web UI is available at `http://localhost:8500`.

### 3. Validate and Start NGINX

From the NGINX installation directory (replacing `<REPO_PATH>` with your local repository path):

```powershell
.\nginx.exe -t -c "<REPO_PATH>\load-balancer\nginx.conf"
Start-Process .\nginx.exe -ArgumentList '-c "<REPO_PATH>\load-balancer\nginx.conf"'
```

### 4. Start the 4 Initial Replicas

In four separate terminals from the project root:

```bash
java -jar target/kata5-server.jar v1 v1-node1 8081
java -jar target/kata5-server.jar v1 v1-node2 8082
java -jar target/kata5-server.jar v2 v2-node1 8091
java -jar target/kata5-server.jar v2 v2-node2 8092
```

Each replica automatically registers itself in Consul on startup and transitions to `Passing` once `/health` succeeds.

## Verification

Run `software.ulpgc.kata5.client.LoadBalancerClientMain` (accepts optional `<baseUrl> <numRequests>` arguments; defaults to `http://localhost:8080 8`):

1. **Initial load balancing**: with all 4 replicas running, requests are evenly distributed between `v1-node1`/`v1-node2` for `/api/v1/books` and between `v2-node1`/`v2-node2` for `/api/v2/books`.
2. **Dynamic scale-down without reloading NGINX**: stop `v1-node2` with `Ctrl + C`, wait ~3 seconds (for the `valid=2s` DNS cache TTL to expire), and re-run the client; 100% of `v1` traffic routes to `v1-node1` with `200 OK`, while `v2` remains unaffected.
3. **Dynamic scale-up without reloading NGINX**: launch a new replica `java -jar target/kata5-server.jar v1 v1-node3 8083`, wait ~3–4 seconds for it to pass `/health` in Consul, and re-run the client; NGINX automatically begins balancing between `v1-node1` and `v1-node3`.

## Stopping the Environment

1. Stop the Java replicas with `Ctrl + C` (they automatically deregister from Consul).
2. Stop NGINX from its installation directory with `.\nginx.exe -s stop`.
3. Stop Consul with `Ctrl + C`.
