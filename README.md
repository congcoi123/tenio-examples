<p align="center">
  <a href="https://github.com/congcoi123/tenio">
    <img src="https://raw.githubusercontent.com/congcoi123/tenio/master/assets/tenio-github-logo.png" alt="TenIO — multiplayer game server framework">
  </a>
</p>

<h1 align="center">TenIO Examples</h1>

<p align="center">
  Runnable servers and clients. Learn TenIO one example at a time.
</p>

<p align="center">
  <a href="https://github.com/congcoi123/tenio"><img src="https://img.shields.io/badge/Java-21%2B-ED8B00?style=flat&logo=openjdk&logoColor=white" alt="Java 21 or newer"></a>
  <a href="https://central.sonatype.com/artifact/io.github.congcoi123/tenio-runtime"><img src="https://img.shields.io/maven-central/v/io.github.congcoi123/tenio-runtime?style=flat&label=tenio-runtime" alt="tenio-runtime on Maven Central"></a>
  <a href="https://central.sonatype.com/artifact/io.github.congcoi123/tenio-engine"><img src="https://img.shields.io/maven-central/v/io.github.congcoi123/tenio-engine?style=flat&label=tenio-engine" alt="tenio-engine on Maven Central"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue.svg?style=flat" alt="MIT license"></a>
</p>

<p align="center">
  <a href="https://github.com/congcoi123/tenio-examples/commits/master"><img src="https://img.shields.io/github/last-commit/congcoi123/tenio-examples?style=flat" alt="Latest commit"></a>
  <a href="https://github.com/congcoi123/tenio-examples/issues"><img src="https://img.shields.io/github/issues/congcoi123/tenio-examples?style=flat" alt="Open issues"></a>
  <a href="CONTRIBUTING.md"><img src="https://img.shields.io/badge/PRs-welcome-brightgreen.svg?style=flat" alt="Contributions welcome"></a>
  <a href="https://discord.gg/ybkNU87Psy"><img src="https://img.shields.io/discord/1146091189456613407?style=flat&logo=discord&logoColor=white&label=Discord" alt="Join the TenIO community"></a>
</p>

<p align="center">
  <a href="#build-and-run">Build &amp; run</a> ·
  <a href="https://github.com/congcoi123/tenio">TenIO</a> ·
  <a href="https://github.com/congcoi123/tenio-core#readme">Core guide</a> ·
  <a href="#java-client-sdk">Java Client SDK</a> ·
  <a href="https://github.com/congcoi123/tenio-examples#readme">Examples</a>
</p>

TenIO Examples `2.0.0` uses Java 21, `tenio-runtime:2.0.0`, and `tenio-engine:1.1.0`.

## Build and run

Build the standalone examples from the repository root with Java 21.

```sh
mvn clean verify
```

When building against a local TenIO Core checkout, install Core first from the Core repository root:

```sh
mvn -Dgpg.skip=true install
```

Provider service descriptors are merged into the executable package so named Stream, Message, Datagram and HTTP providers can be discovered together. The executable package defaults to example1's login server. Run it from the examples directory:

```sh
java -jar target/tenio-examples-2.0.0-jar-with-dependencies.jar configuration.example1.xml
```

For another entry point, use the assembled JAR as the classpath:

```sh
java -cp target/tenio-examples-2.0.0-jar-with-dependencies.jar com.tenio.examples.example3.TestServerAccessDatagramChannel configuration.example3.xml
java -cp target/tenio-examples-2.0.0-jar-with-dependencies.jar com.tenio.examples.example3.TestClientAccessDatagramChannel
```

Every XML selects schema version 2. A named `game` Stream listener uses the NIO TCP provider; a named `motion` Datagram listener declares `depends-on="game"`; a named `web` Message listener selects the WebSocket provider. HTTP belongs under `Services`. Only listeners required by each example are declared. Start each server before its client. Each server has an explicit package scope for component discovery. Example 1 keeps the runnable entry point separate from its server component package. Start separate examples in separate JVMs; the server runtime still contains global services. TCP uses port 8032 unless its configuration says otherwise. Clients currently target localhost; the shared transports also accept explicit remote hosts.

The normal configuration declares the intended Player and Room limits, listener topology, and application policy. TenIO derives bounded runtime capacity from the effective JVM CPU/heap and configured population. For each built-in reliable listener (Stream or Message), the default physical connection cap is `min(65535, max-number-players + effective concurrent admissions)`. This is listener-local; the registered Player limit and admitted-source-IP limit are shared across reliable listeners. Explicit validated overrides remain available for measured tuning. The default Datagram topology is one reader and one socket per reader; the counts multiply, and shared-port tuning should only be used after measurement and platform validation. See the [Core configuration manual](https://github.com/congcoi123/tenio-core/blob/master/docs/configuration-overrides.md).

**Configuration acceptance:** the local verified Core candidate passed the Examples root build and its two tests, Examples 15–18 builds, and all eight SDK walkthroughs against Example 14. Both reliable listeners reported the automatic cap 1,256 from 1,000 Players plus 256 admission tasks. This is local artifact verification, not a published-release claim.

## Simple server with configuration overrides

Example 0 echoes ZeroMap and MessagePack messages and shows the effective server name, TCP endpoint, and greeting at startup. The launcher forwards `main(String[] params)` to `ApplicationLauncher.run(TestSimpleServer.class, params)`.

Build the examples, then run this from the repository root:

```sh
java -cp target/tenio-examples-2.0.0-jar-with-dependencies.jar com.tenio.examples.example0.TestSimpleServer "--server-name=Override Demo" --server-address=127.0.0.1 --transport.game.port=8039 "--extension.greeting=Hello from the command line"
```

The bundled XML supplies the baseline. The arguments change the server name and listen port and add a greeting that the XML does not declare. Look for:

```text
[SIMPLE SERVER] Override Demo | TCP 127.0.0.1:8039 | Hello from the command line
```

Open another terminal and connect the client to the new port:

```sh
java -cp target/tenio-examples-2.0.0-jar-with-dependencies.jar com.tenio.examples.example0.TestSimpleClient 8039
```

The client receives `Hello from the command line: <player>` on login. In IntelliJ, use the same server options under **Program arguments** and set the client's program argument to `8039`. Omit the client argument to connect on the default port, `8032`. To select an external XML file for the server, add a leading XML path or a `--config=path/to/server.xml` option.

[TenIO Core configuration override reference](https://github.com/congcoi123/tenio-core/blob/master/docs/configuration-overrides.md)

Reliable connection handlers use `ReliableConnection` regardless of provider.
Datagram authentication results contain `Optional<DatagramConnection>`; examples
send the assigned routing identifier only to the exact owning reliable connection.
See the [TenIO transport guide](https://github.com/congcoi123/tenio-core/blob/master/docs/transports/README.md).

## Examples

| Package | Demonstrates | Configuration |
| --- | --- | --- |
| example0 | Minimal server and mixed ZeroMap/MsgPack echoes | Embedded default; accepts an XML path and program overrides |
| example1 | Login, custom codec extension points | configuration.example1.xml |
| example2 | Finite state machine and message dispatch | No network server |
| example3 | TCP login, UDP registration, routing ID, ZeroMap echo | configuration.example3.xml |
| example4 | Movement simulation, steering, UDP statistics | configuration.example4.xml |
| example5 | Entity/component/system simulation | No network server |
| example6 | TCP echo load generator | configuration.example6.xml |
| example7 | WebSocket room server and dependency-free JDK transport test client | configuration.example7.xml |
| example8 | HTTP server and Java HttpClient request | configuration.example8.xml |
| example10 | TCP login and MsgPack UDP registration/echo | configuration.example10.xml |
| example11 | Custom terminal commands | configuration.example11.xml |
| example12 | Profile-selected components, factory methods, fields and event handlers | Three configurations below |
| example13 | Framework services: command routing/execution, recovery, delivery, performance, room discovery and replicated state | configuration.example13.xml |
| example14 | Standalone Java 7 SDK: TCP/UDP, WebSocket, rooms, commands, recovery and state | configuration.example14.xml |
| example15 | Spring MVC, Spring Data JPA with H2, and TenIO TCP commands sharing one transactional service | [Spring Boot leaderboard](docs/example15.md) |
| example16 | Micronaut lifecycle, constructor injection and a TenIO TCP command | [Micronaut greeting](docs/example16.md) |
| example17 | Quarkus CDI and TenIO TCP, packaged as a separate JVM app | [Quarkus greeting](docs/example17.md) |
| example18 | Vert.x worker lifecycle, event bus and TenIO TCP | [Vert.x greeting](docs/example18.md) |
| example19 | Authenticated two-JVM Cluster chat, acknowledgement and presence snapshots | [Cluster Messaging](docs/example19.md) |

Example6 defaults to 100 clients. Use `-Dtenio.clients=10000` before the main class to opt into a larger load test. It uses one platform reader thread per client and is a demonstration, not a high-scale benchmark driver.

## Example 7: WebSocket Server and JDK Test Client

Start the server, then run the client in another terminal:

```sh
java -cp target/tenio-examples-2.0.0-jar-with-dependencies.jar com.tenio.examples.example7.TestServerWebsocket configuration.example7.xml
java -cp target/tenio-examples-2.0.0-jar-with-dependencies.jar com.tenio.examples.example7.TestClientWebsocket
```

`TestClientWebsocket` uses the JDK `java.net.http.WebSocket` transport and TenIO Foundation MessagePack
serialization. It requires no external browser client, WebSocket client library or client SDK.
The examples remain Java 21 applications; this test client is separate from the official Java SDK.

The client logs in, joins `test-room`, sends a fragmented movement packet, verifies its echo,
checks ping/pong, closes cleanly and exits. Each wait has a timeout, and malformed responses
make the run fail. The room remains available while empty, so a delayed client can still join.
The room accepts two participants. Run clients with distinct names when testing broadcasts.

An optional URI and player name can be passed after the main class:

```sh
java -cp target/tenio-examples-2.0.0-jar-with-dependencies.jar com.tenio.examples.example7.TestClientWebsocket ws://localhost:8033/websocket Alice
```

The configuration binds to `127.0.0.1` and disables TenIO packet compression for this plain
MessagePack example. Change `server-address` to `0.0.0.0` for remote IPv4 clients. Each complete
WebSocket message contains one TenIO packet: a one-byte MessagePack header followed by its
payload, without a TCP length prefix. Text frames are unsupported.

For WSS, enable `websocket-using-ssl`, configure the server JKS keystore with
`-Dkeystore.file.path` and `TENIO_KEYSTORE_PASSWORD`, and use a `wss://` URI. The JDK client
uses its standard TLS trust and hostname verification. For a private CA, configure the client
JVM's `javax.net.ssl.trustStore` and `javax.net.ssl.trustStorePassword`; do not disable TLS checks.
See the [core WebSocket guide](https://github.com/congcoi123/tenio-core#websocket-transport).

## Example 11: Desktop Monitoring and Custom Commands

Run the server with `configuration.example11.xml`. It enables `monitor` and `history`.
On a machine with a graphical desktop, TenIO opens the monitor window. Enter `help`
to see the available commands. Try `player logout first` after connecting a test
client, then run `history` to see the disconnect. Use Up and Down to recall commands.

Example 11 selects automatic command mode through `CommandPolicy`. Its echo client now uses
short `op=3`; gameplay packets without a valid `op` are rejected. Other examples keep their
existing event handlers. ZeroMap commands use short `op=1`
and string `name` to create a room, or short `op=2` and string `chat` to send a
message to the current room. Room creation is limited to 1 request per second with a
burst of 2, and chat to 2 per second with a burst of 4, per player. Enter `limits` to
see accepted and rejected requests. TenIO also applies its normal bounded Player and Room command mailboxes.

Remove `monitor` from the example profile to run without the window and system
commands. With `history` still present, TenIO writes a TSV file under `logs/history/`.
See the TenIO Core README for the full profile reference.

## Example 12: Profiles

Run the same server with different XML files:

```sh
java -cp target/tenio-examples-2.0.0-jar-with-dependencies.jar com.tenio.examples.example12.TestServerProfiles configuration.example12.development.xml
```

In another terminal:

```sh
java -cp target/tenio-examples-2.0.0-jar-with-dependencies.jar com.tenio.examples.example12.TestClientProfiles
```

Stop the server, then repeat with another configuration:

| XML file | Active profiles | Selected behavior |
| --- | --- | --- |
| configuration.example12.development.xml | development | Development greeting component and development Banner factory method |
| configuration.example12.production.xml | production | Production greeting component and production Banner factory method |
| configuration.example12.development-metrics.xml | development,metrics | Development behavior plus LoginMetrics, profile-gated field injection and MetricsHandler |

The production profile is an instructional configuration, not a hardened deployment template.

The corresponding source examples are:

- `DevelopmentGreetingService` / `ProductionGreetingService`: alternative `@Component(profile = "...")` implementations of `GreetingService`.
- `BannerFactory`: `@BeanFactory(profile = {"development", "production"})` and per-method `@Bean(profile = "...")` selection.
- `ProfileServices`: shared components can inject the selected implementation; `@Autowired(profile = "metrics")` activates a required field only for metrics.
- `MetricsHandler`: `@EventHandler(profile = "metrics")` adds optional CCU reporting.
- `TestServerProfiles`: `@Bootstrap(profile = {"development", "production"})` admits either base profile.

XML selects profiles under the top-level Server/Properties section:

```xml
<Property name="profile">development,metrics</Property>
```

Profile names are trimmed and case-sensitive. An annotation's listed names are OR alternatives. Empty annotation restrictions participate in every profile; they do not imply a profile named `default`. XML must supply at least one profile. Selection happens at startup and is not a runtime feature toggle. Profiles do not replace bean qualifiers.

Choose **one** of development or production in this example. Activating both introduces competing implementations and factory products. Using only metrics omits the base profile needed by the bootstrap and greeting service. Other examples explicitly select `default` and keep their unrestricted annotations.

## Example 13: Framework services

Build the examples from the repository root and start the server:

```sh
mvn clean verify
java -cp target/tenio-examples-2.0.0-jar-with-dependencies.jar com.tenio.examples.example13.TestServerCapabilities configuration.example13.xml
```

In a second terminal, run the finite walkthrough client:

```sh
java -cp target/tenio-examples-2.0.0-jar-with-dependencies.jar com.tenio.examples.example13.TestClientCapabilities
```

| Framework feature | Example implementation | What to observe |
| --- | --- | --- |
| Ordered, bounded commands | `CapabilityCommands.Ready` uses `ROOM`, shared room mailbox capacity 64 (XML), 2 requests/second, burst 4. `State` uses `PLAYER`; `Delivery` uses `CONCURRENT`; `Rooms` keeps default `INLINE`. | All command envelopes use short `op`. Startup shows `COMMAND` routing and registered names. The cached startup flag avoids registry checks in event mode. Missing, malformed and unknown codes never become player-message events. |
| Authenticated recovery | `CapabilityRecovery`, player enrollment in the login handler, and the client's second TCP connection. | The client keeps a private token, reconnects with it, verifies rotation, and checks that room/player state survives. The policy uses default snapshot strategy and 30-second grace. Capture, mutation and response use the same room monitor. |
| Response delivery | `CapabilityCommands.Delivery` sends important, replaceable (`demo-position`, two-second TTL) and best-effort responses. | The client verifies all three when the queue is healthy. Under backlog, only queued/unclaimed replaceable updates may be superseded; best-effort messages may be dropped. This does not acknowledge delivery. |
| Performance history | The XML includes `performance`; `monitor` opens the local Performance tab on a graphical desktop. | Wait at least five seconds for samples under `logs/performance/`. Use `performance 5` in the monitor to load five minutes. Performance history is exported to files even in headless mode. |
| Public room discovery | `CapabilityFeatures` explicitly publishes one `demo` room; `Rooms` subscribes before taking a bounded page, acknowledges its revision and closes its subscription. | The client receives one public summary with room ID, name, free slots and state. Internal properties/passwords are not published. For a continuing lobby, retain the subscription, poll changes and requery on `RESET`. |
| Typed replicated state | Room `ready` is server-writable and room-visible; player `ready` is owner-visible and client-writable. The ready handler snapshots/polls a scoped subscription. | The client updates at the current revision, sees a delta, retries a stale revision and verifies rejection without changing state, then checks the recovery snapshot. |

All gameplay requests are `ZeroMap` values. Codes are encoded with `putShort`, revisions with
`putLong`, and `ready` with `putBoolean`. Login remains a connection handshake.

| `op` | Request fields besides `op` | Response |
| --- | --- | --- |
| `42` | `ready`: boolean; `revision`: last player-state revision received | `kind=ready` and a new revision, or `kind=conflict` with the current snapshot |
| `43` | None | `kind=rooms`, page revision, total and bounded public summaries |
| `44` | None | `kind=state`, player/room ID, revision and audience-filtered ready flags |
| `45` | None | `kind=important`, `kind=position`, `kind=effect` under a healthy queue |

The sample `ZeroMapCommandPolicy` implements the application's wire contract (`op` must be a
short). Core does not reserve this key. Choose **one** receive mode: no policy means
`EventReceivedMessageFromPlayer`; a policy plus registered commands means command handlers only.
Mixed registrations produce a startup warning. `DatagramPacketPolicy` remains a separate UDP
transport-envelope policy; it is not the command router. See the
[core default rules](https://github.com/congcoi123/tenio-core#extension-points-and-default-rules)
for overrides, fallback methods, queue thresholds, recovery bounds and room strategies.

This is a **localhost teaching example**: the login identity is not authenticated and the TCP
transport is not encrypted. Use authenticated login and an encrypted connection before deploying
recovery tokens remotely. The client never prints the token. State and directory envelopes are
application-defined; TenIO does not automatically broadcast them. Delivery routes select reliable or Datagram capability; queue ownership and backpressure remain provider-independent. The walkthrough does not
simulate congestion or replay gaps; core regression tests cover those behaviors.

Run the finite `TestClientCapabilities` walkthrough against that server to verify invalid command envelopes, state conflicts and recovery. Stop the server after the client exits. The server exports performance samples when the performance profile is active.

## Example 14: Standalone Java Client SDK

This server pairs with the [TenIO Java Client SDK](https://github.com/congcoi123/tenio-java-client-sdk) and its console/Swing tools. The server uses Java 21 and TenIO Core; the standalone SDK and its console/Swing tools run on Java 7+. Server-side handlers depend on the runtime; the SDK remains an independent client artifact.

Build the examples, then run from this repository directory:

```sh
mvn clean install
java -Dlog4j.configurationFile=log4j2.sdk-showcase.xml -cp target/tenio-examples-2.0.0-jar-with-dependencies.jar com.tenio.examples.example14.TestServerSdkShowcase configuration.example14.xml
```

The dedicated INFO configuration avoids logging authentication payloads. Defaults are TCP 8032, UDP 20004, WebSocket 8033 (`/websocket`) and HTTP 9999 (`/ping`), bound to localhost. The selected server profiles enable metrics, local monitoring, history and performance archives. The monitor window is skipped on headless hosts.

For the bundled console/Swing walkthrough, clone the [SDK repository](https://github.com/congcoi123/tenio-java-client-sdk). Build its two independent Maven projects with JDK 17, then start the walkthrough in another terminal:

```sh
mvn -f sdk/pom.xml -Dgpg.skip=true clean install
mvn -f tools/pom.xml -Dgpg.skip=true clean install
```

These source-build commands are only needed to build the tools locally; client applications can use the Maven Central dependency above directly.

```sh
java -jar tools/target/tenio-client-tools-1.0.1-jar-with-dependencies.jar --showcase tcp://localhost:8032 http://localhost:9999/ping zero
java -jar tools/target/tenio-client-tools-1.0.1-jar-with-dependencies.jar --showcase tcp://localhost:8032 http://localhost:9999/ping msgpack
java -jar tools/target/tenio-client-tools-1.0.1-jar-with-dependencies.jar --showcase ws://localhost:8033/websocket http://localhost:9999/ping zero
```

The walkthrough registers listeners explicitly and checks two-player login, create/join/leave, room/channel chat, rate-limit counters, room discovery, ready-state revisions/conflicts, delivery options, scheduler samples, HTTP and token-rotating recovery. Native TCP and WebSocket runs both check UDP-only echo and fresh UDP registration after same- or cross-transport recovery. The motion Datagram companion depends on either the named game Stream listener or web Message listener. Browser clients cannot open raw UDP sockets and use the reliable connection alone. Run `python verification/check-showcase.py` from the SDK repository for all eight combinations.

| Operation | Meaning | Example fields after `command <code>` |
| --- | --- | --- |
| 1 | Echo | `text:string="Hello SDK"` |
| 2 | Create room | `name:string="SDK room"` |
| 3 | Join room | `room:long=2` |
| 4 | Room chat; 2/second, burst 4 | `text:string="Hello room"` |
| 5 | Set player ready at an expected revision | `ready:boolean=true revision:long=1` |
| 6 | Public room discovery | None |
| 7 | Caller-visible state snapshot | None |
| 8 | Delivery policy demonstration | None |
| 9 | Leave room | None |
| 10 | Channel chat | `text:string="Hello channel"` |
| 11 | Chat limit counters | None |
| 12 | Application keepalive | None |

Run the SDK launcher without arguments for its native-style Swing window, or with `--console` for a terminal. Start with `connect tcp://localhost:8032 zero`, then `login Alice`. `help`, `stats` and `clear` are local SDK tool commands; they are separate from server administrator commands. The finite walkthrough handles credentials, heartbeat and recovery programmatically. Generic debug tools intentionally do not assume those application payloads.

Reliable connection heartbeat runs every 5 seconds after login; registered UDP keepalive runs every 10 seconds. Primary reliable connection receive timeout is 30 seconds, scanned by the framework maintenance scheduler. Datagram traffic does not refresh the primary reliable connection receive timeout. The server's `TickJob` uses `@Scheduled` and creates no executor itself.

This example uses local demonstration names, not account authentication. The command codes and payloads illustrate an application protocol; they are not reserved SDK operations.

WebSocket walkthroughs also send a request larger than 64 KiB to exercise SDK fragmentation.
The SDK keeps its own 1.0.1 artifact version and requires no server library at runtime.

## Framework integration examples

Examples 15–18 are separate Maven projects. Each directory includes its own POM, server and client sources, and XML configuration. Use the example directory as the working directory. In IntelliJ, import the example's `pom.xml` as a Maven project.

| Maven project | What it demonstrates | Walkthrough |
| --- | --- | --- |
| [Example 15](integrations/example15/pom.xml) | Spring MVC and a TenIO TCP command share a transactional JPA service with H2. | [Spring Boot leaderboard](docs/example15.md) |
| [Example 16](integrations/example16/pom.xml) | A TenIO TCP command uses a Micronaut-injected service. | [Micronaut greeting](docs/example16.md) |
| [Example 17](integrations/example17/pom.xml) | Quarkus CDI registers TenIO handlers in a packaged JVM application. | [Quarkus greeting](docs/example17.md) |
| [Example 18](integrations/example18/pom.xml) | A TenIO command requests a response over the Vert.x event bus. | [Vert.x greeting](docs/example18.md) |

If a matching integration artifact is unavailable in your Maven repository, install Core and the matching adapter from the Core checkout. For example, install the Spring Boot starter from the Core repository root with:

```sh
mvn -f integrations/spring-boot/pom.xml -Dgpg.skip=true install
```

## Shared Example Client

`client/TCP`, `client/UDP`, `ClientCodec` and `ClientTasks` centralize transport and task lifecycle behavior. New code should connect explicitly, assign its fields, configure error/disconnection handlers, then start receiving. Constructor callbacks remain only as compatibility adapters.

TCP sends are synchronous and serialized. Listener callbacks run on the reader and must remain short; the simple echo examples schedule delayed sends instead of sleeping in callbacks. Closing a transport stops its reader; close owned timers and UDP together when TCP disconnects. UDP decodes only the received byte range and filters unrelated senders in peer-specific mode.

The sample compression/encryption classes are **pass-through teaching placeholders**. They neither compress nor protect data and must match the server's configured codecs. UDP registration by player name demonstrates the flow; a deployed application needs authenticated registration. Configure primary reliable connection receive expiry only alongside a suitable application heartbeat. Datagram activity cannot refresh the primary reliable connection receive timeout.

## Java Client SDK

Use the official [TenIO Java Client SDK](https://github.com/congcoi123/tenio-java-client-sdk) to connect Java applications to TenIO servers. SDK **1.0.1** supports Java **7+**, manually registered event listeners, TCP/TLS, WebSocket, UDP and Zero/MessagePack payloads. It integrates with console applications, Swing, LibGDX and other Java frameworks. Server-side Core requires Java **21+**.

Add the SDK dependency to your **client application's** `pom.xml`:

```xml
<dependency>
    <groupId>io.github.congcoi123</groupId>
    <artifactId>tenio-client</artifactId>
    <version>1.0.1</version>
</dependency>
```

Resolve the SDK from [Maven Central](https://central.sonatype.com/artifact/io.github.congcoi123/tenio-client/1.0.1) when published, or install the matching SDK checkout locally before building. The client does not need Core or Engine as runtime dependencies.

See [Example 14](#example-14-standalone-java-client-sdk) for the matching showcase server and SDK tools walkthrough, or [TenIO Draw](https://github.com/tengames/tenio-draw) for a complete collaborative drawing application.

## Requirements
Java 21+

## License
The [`TenIO`](https://github.com/congcoi123/tenio) project is currently available under the [MIT](LICENSE) License.

## Changelog
Please check out the [changelog](CHANGELOG.md) for more details.

## Contributing
Please check out the [contributing guideline](CONTRIBUTING.md) for more details.

## Installation
GitHub
```sh
$ git clone https://github.com/congcoi123/tenio-examples.git
```

> Happy coding !

The server examples use Foundation from the matching Core reactor. Example4 directly uses Foundation for application logging and workers, alongside a rebuilt standalone Engine that has no TenIO or logging dependencies. Resolve the matching local candidate artifacts, not an earlier Engine with the same version; do not combine Common and Foundation.
