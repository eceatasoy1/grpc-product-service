# COMP301 – Software Architectures
## Building a gRPC-Based Product Service

| | |
|---|---|
| **Student name(s)** | Gülsüm Ece Atasoy |
| **Student number(s)** | 20222905047 |
| **Course / assignment** | COMP301 Software Architectures – gRPC Product Service Lab |

A standalone **Product Service** implemented with **gRPC Java** and **Protocol Buffers**. It has a server and a separate client. It demonstrates unary RPCs, server streaming, `NOT_FOUND` error handling, deadlines, binary serialization and schema evolution. Products are kept in an in-memory repository: no database, Spring Boot or Docker.

## Prerequisites

- JDK 21 (`java -version`)
- Maven 3.9.x (`mvn -version`)
- Internet access the first time you build, so Maven can download gRPC, Protobuf and the `protoc` compiler

Versions are pinned in `pom.xml`: gRPC Java `1.86.0`, Protobuf `3.25.9`, `protobuf-maven-plugin 0.6.1`, `os-maven-plugin 1.7.1`.

## Project structure

```
src/main/proto/product.proto                                   Protobuf contract (messages + ProductService)
src/main/java/com/example/product/repository/ProductRepository In-memory product store (9 products)
src/main/java/com/example/product/server/ProductServiceImpl    RPC implementations
src/main/java/com/example/product/server/ProductServer         Starts the server on localhost:9090
src/main/java/com/example/product/client/ProductClient         Calls all RPCs
src/main/java/com/example/product/serialization/SerializationDemo  Task 5.1 (hex serialization)
```

Generated code is written to `target/generated-sources/` and is not committed.

## Build

```bash
mvn clean compile
```

## Run

**Host / port:** `localhost:9090`

Open two terminals in the project root.

**Terminal 1 – server**
```bash
mvn exec:java -Dexec.mainClass="com.example.product.server.ProductServer"
```

**Terminal 2 – client**
```bash
mvn exec:java -Dexec.mainClass="com.example.product.client.ProductClient"
```

**Serialization demo (Task 5.1; no server needed)**
```bash
mvn exec:java -Dexec.mainClass="com.example.product.serialization.SerializationDemo"
```

### Deadline test (Task 4.3)

Every unary client call uses `stub.withDeadlineAfter(2, TimeUnit.SECONDS)`. To make the deadline expire, start the server with an artificial 3-second delay in `GetProduct`. The delay is **disabled by default**.

```bash
# Terminal 1 – server with a 3-second delay in GetProduct
mvn exec:java -Dexec.mainClass="com.example.product.server.ProductServer" -Dproduct.simulateDelayMs=3000

# Terminal 2 – client (same command as usual)
mvn exec:java -Dexec.mainClass="com.example.product.client.ProductClient"
```

Each `GetProduct` call then prints `DEADLINE_EXCEEDED: server did not respond within 2 seconds`. For the normal demonstration, start the server without `-Dproduct.simulateDelayMs`.

## Protobuf contract (summary)

| Message | Fields |
|---|---|
| `Product` | `int32 product_id = 1`, `string name = 2`, `string description = 3`, `double price = 4`, `bool available = 5`, `string category = 6`, `float rating = 7` |
| `ProductRequest` | `int32 product_id = 1` |
| `ProductListRequest` | *(empty)* |
| `ProductListResponse` | `repeated Product products = 1` |

```proto
service ProductService {
  rpc GetProduct (ProductRequest) returns (Product);
  rpc GetAvailableProducts (ProductListRequest) returns (ProductListResponse);
  rpc StreamProducts (ProductListRequest) returns (stream Product);
}
```

## Implemented features

- **Repository:** 9 products in the Electronics, Books, Home and Accessories categories. Six are available and three are unavailable (IDs 3, 5 and 9).
- **GetProduct:** returns the product, or `NOT_FOUND` for an unknown ID.
- **GetAvailableProducts:** returns one `ProductListResponse` containing only available products.
- **StreamProducts:** sends each available product separately with `onNext()`, then calls `onCompleted()`. Failures are reported with `onError()`.
- **Client:**
  - calls `GetProduct` for IDs 1, 4 and 7
  - calls `GetAvailableProducts`
  - requests ID 999 and checks that the status is `NOT_FOUND`
  - consumes `StreamProducts` through a blocking `Iterator`, printing each product as it arrives
  - closes the channel in a `finally` block
- **Deadline:** 2-second deadline on unary calls; `DEADLINE_EXCEEDED` is caught and reported.
- **Schema evolution:** `float rating = 7` was added to `Product` using the next unused field number. Existing field numbers were not changed. Ratings are set for every sample product and shown by the client.

## Task 5.1 – Serialization output

```
Serialized ProductRequest(productId=150): 08 96 01 (3 bytes)
Decoded productId: 150
Round-trip OK: true
```

- `08` is the tag: (field number 1 << 3) | wire type 0 (varint).
- `96 01` is 150 as a varint: `0x96` holds the low 7 bits (0x16 = 22) with the continuation bit set, and `0x01` adds 1 × 128. Together, 22 + 128 = 150.

## Incomplete features

None. All required tasks are implemented.
