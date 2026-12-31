# Example 19: Cluster Messaging

Two independent TenIO JVMs exchange authenticated application messages directly. The example uses simulated local presence and console chat, not a shared player store or a client-facing cluster protocol.

```text
Alpha JVM (game 19063)             Beta JVM (game 19064)
local console + presence           local console + presence
   EventClusterRequest  <------>   EventClusterRequest
Cluster port 19061      mutual TLS  Cluster port 19062
    request chat/announce ----->   display chat, return ACK
    demand presence/view ------>   return complete local view
```

## Build

From the repository root, use Java 21 and Python 3. Use the same isolated Maven repository for installing the matching Core checkout and building this example; never replace the normal Maven cache with a development candidate. Set the environment variable once, run the Core install command from the Core checkout, then run the Examples package command from the Examples root in the same terminal.

Windows CMD:

```bat
set "TENIO_EXAMPLES_M2=%TEMP%\tenio-example19-m2"
mvn.cmd "-Dmaven.repo.local=%TENIO_EXAMPLES_M2%" -Dgpg.skip=true -DskipTests install
mvn.cmd "-Dmaven.repo.local=%TENIO_EXAMPLES_M2%" clean package
```

Unix shell:

```sh
export TENIO_EXAMPLES_M2="/tmp/tenio-example19-m2"
mvn "-Dmaven.repo.local=$TENIO_EXAMPLES_M2" -Dgpg.skip=true -DskipTests install
mvn "-Dmaven.repo.local=$TENIO_EXAMPLES_M2" clean package
```

The shaded package merges ServiceLoader entries. The reciprocal XMLs, [alpha](../configuration.example19.alpha.xml) and [beta](../configuration.example19.beta.xml), declare separate game and Cluster ports. Both bind loopback only. Ensure ports 19061–19064 are free.

## Run automatically

Windows CMD:

```bat
scripts\cluster-example.cmd demo
```

Linux/macOS:

```sh
sh scripts/cluster-example.sh demo
```

This starts both JVMs with fresh, short-lived self-signed EC keys (two days); each PKCS12 store contains the local private key and the other peer's certificate only. The generated directory and random password file are beneath ignored `target/`. Do not reuse these credentials outside the disposable localhost demo. Delete the generated directory after both peers stop.

## Run interactively

Run `scripts/cluster-example.cmd setup` (or `sh scripts/cluster-example.sh setup`) once. Copy the printed directory. In separate terminal windows run:

```bat
scripts\cluster-example.cmd alpha "<generated-directory>"
scripts\cluster-example.cmd beta "<generated-directory>"
```

For Unix use `sh scripts/cluster-example.sh alpha "<generated-directory>"` and the corresponding beta command. Wait for READY on each peer. In alpha type `chat Hello beta`; beta displays the message with the authenticated sender identity and alpha prints an asynchronous ACK. In beta type `presence Bob`; in alpha type `snapshots` to request two fresh complete snapshots, one per demand credit. Type `denied` to exercise a non-allowlisted route, `timeout` to exercise a bounded deadline, and `stop` to shut down either peer. After beta stops, another chat from alpha fails without stopping alpha. Type `stats` to display local cumulative per-peer completion/failure/rejection/pending and byte counters.

Expected key lines:

```text
READY alpha
READY beta
CHAT alpha -> beta: hello beta
RESULT chat/announce ACK beta
SNAPSHOT beta:Bob
SNAPSHOT beta:Bob
SNAPSHOTS_DONE
FAILED private/denied ...
FAILED diagnostics/wait ...
FAILED chat/announce ...
STATS beta completed=... failed=... rejected=... pending=0 sentBytes=... receivedBytes=...
PASS: two-peer Cluster Messaging walkthrough
```

## What the code demonstrates

- The single `EventClusterRequest` validates application data and uses the authenticated peer ID supplied by the provider, never a caller-provided identity.
- `EventClusterLifecycle.onClusterReady` receives the local `ClusterClient`; local readiness does not guarantee remote availability.
- `request` returns immediately with a completion stage. An ACK means the receiving application processed this chat request, not durable delivery. An exceptional completion is not proof the remote application did nothing; do not blindly retry.
- `snapshots` is a cold Flow publisher. Each demand credit issues one read-only request; the subscriber cancels after two complete snapshots. A failed subscription terminates; subscribe again to refresh.
- The diagnostic route deliberately never completes, without blocking a worker. The configured deadline retires the exchange. Unknown/disallowed routes are rejected; the offline case is observed separately.

Production systems require application authentication, authorization, idempotency, rate limits, secure secret management and appropriate certificate rotation. This demo is intentionally private loopback only.
