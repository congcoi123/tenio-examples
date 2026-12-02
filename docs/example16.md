# Example 16 · Micronaut and TenIO

Micronaut instantiates `GreetCommand` and injects `GreetingService`. TenIO routes command `1` to that instance and sends its reply over TCP. The greeting text comes from Micronaut configuration, and the TenIO XML selects the server port and profile.

## Install the local snapshots

Use JDK 21. From the TenIO Core repository containing the integrations, run:

```sh
mvn -Dgpg.skip=true install
mvn -f integrations/spring-boot/pom.xml install
mvn -f integrations/micronaut/pom.xml install
mvn -f integrations/vertx/pom.xml install
```

The Examples build compiles both framework demos and uses both local artifacts.

## Run in IntelliJ

Reload the root Examples POM in IntelliJ. Run `com.tenio.examples.example16.MicronautGameApplication` using JDK 21, the `tenio-examples` module, and the repository root as the working directory. Leave the program arguments empty. If the IDE reports missing Micronaut bean definitions, enable annotation processing or delegate the build to Maven.

The app activates the Micronaut environment `example16`, which loads `src/main/resources/application-example16.properties`. That file enables TenIO and selects `configuration.example16.xml`. The XML activates the TenIO profile `micronaut-demo` and binds TCP to `127.0.0.1:8032`. Stop any other example using that port first.

Run `com.tenio.examples.example16.GreetingClient` in another IntelliJ configuration with program argument `Bob`. It should print `Hello from Micronaut, Bob`.

## Run from the command line

Run both commands from the Examples repository root, in separate terminals.

```sh
mvn compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=com.tenio.examples.example16.MicronautGameApplication
mvn org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=com.tenio.examples.example16.GreetingClient "-Dexec.args=Bob"
```

Change `example16.greeting` in `application-example16.properties` and restart the server to try a different reply. Press Ctrl+C in the server terminal to close the context and stop TenIO.
