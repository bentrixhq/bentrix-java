# Bentrix SDK for Java

The Java client of [Bentrix](https://bentrix.net) — charts, a replay laboratory and trading through your own MetaTrader — for a program or an agent.

It finds the Bentrix running on this computer through the agents folder Bentrix writes at every start, pairs with it under the name you give — the name you see in ☰ › Settings › **Agents**, where the pairing's permissions are set — and calls every tool of Bentrix's capability catalogue over MCP. Nothing is typed: no address, no key.

The client is generated from the catalogue of the Bentrix release it came with, and checks when it connects that the running Bentrix serves the same major version.

## What you need

A JDK 21 or later (22 or later for the engine below), and Bentrix open on the same computer.

## Install

Everything is the one artifact `net.bentrix:bentrix` on Maven Central - the client of a running Bentrix and the engine in your own process. With Maven:

```xml
<dependency>
  <groupId>net.bentrix</groupId>
  <artifactId>bentrix</artifactId>
  <version>0.3.1198</version>
</dependency>
```

With Gradle: `implementation("net.bentrix:bentrix:0.3.1198")`.

Or from a clone of this repository, compiled with your program:

```bash
javac -d out mcp/src/net/bentrix/*.java MyAgent.java
java -cp out MyAgent
```

## Connect

```java
import net.bentrix.Bentrix;

try (Bentrix b = Bentrix.connect("my-agent")) {
    Object state = b.workspace.getState();
    // a fragment: home, owner and bench are the three parts of a workbench's uri, read from the state; then:
    Object book = b.trade.book(home, owner, bench);
}
```

A workbench as one object: its orders, its book, its clock.

```java
import net.bentrix.Bench;

Bench bench = Bench.open(b);
Bench.Answer answer = bench.buy(0.1, new Bench.BuyOptions().sl(2300.0));
System.out.println(answer.ok() ? answer.outcome : answer.reason);
bench.step(new Bench.StepOptions().interval("H1"));
```

`Bentrix.connect(name, key)` - or `BENTRIX_AGENT_KEY` with `Bentrix.connect(name)` - presents a key made on this computer (Settings › Agents › Add an agent, or one made on your account page): the key is the bearer, nothing is paired and `local.secret` is not read. Keep a key in your own secret store, never in a repository; it is the whole of the agent's access, and Settings › Agents lists it, narrows it and revokes it.

A key made on **another** computer (`bxr_...`, from that computer's Settings › Agents › Add an agent) goes through the engine library, `libbentrix`, which Bentrix's installer puts in its folder (`BENTRIX_FFI` names the file and `BENTRIX_FFI_DIR` its folder, if it is elsewhere): the library opens a sealed link to that computer and this client talks to it through a door on this one, so no application needs to run here. The same `key` argument and `BENTRIX_AGENT_KEY` carry it; the link ends with the process. It needs Java 22 or later, run with `--enable-native-access=ALL-UNNAMED`.

## The engine in your own process

The same artifact's `net.bentrix.engine.Local` and the Gym's `net.bentrix.engine.TradingEnv` — from a clone, `src/net/bentrix/engine/Local.java`, `Native.java` and `TradingEnv.java`, compiled with the client above — run Bentrix's engine inside your program, with no window, through Java's Foreign Function and Memory API: Java 22 or later, run with `--enable-native-access=ALL-UNNAMED`. The engine is Bentrix's own library, `libbentrix`, which Bentrix's installer puts in its folder (`%LOCALAPPDATA%\Programs\BENTRIX\libbentrix.dll` on Windows) and the binding finds there; `BENTRIX_FFI` (the file) or `BENTRIX_FFI_DIR` (its folder) names another. It runs for a computer signed in to Bentrix with Plus or Pro; with Free, connect to the running application as above.

## Changes

**0.3.906** - the Java client is in the package a Java user imports, its exceptions are one tree, and a workbench answers records. The package rename cannot be aliased and the answers' types changed, so these are breaks; the code that has to change is its imports and what it does with an answer.

- The package is `net.bentrix` (it was `bentrix.mcp`); the engine in your process is `net.bentrix.engine` (it was `bentrix`). `Json` and the root exception are in `net.bentrix` too.
- The exceptions are top-level classes of `net.bentrix`, all under `BentrixException`: `RpcException`, `ToolException`, `NotRunningException`, `PairingRefusedException`, `IncompatibleCatalogueException`, `JobFailedException`, `RefusedException`, `DeclinedByThePersonException`, `EvalFailedException`, `OutputRefusedException` (they were nested in `Client`, `Bench`, `Forecast` and `Output`; `McpException` is now `BentrixException`, and an output's refusal is a `BentrixException` where it was an `IllegalArgumentException`). The old nested names are gone: a `catch (Client.ToolException e)` is a compile error, not a silent miss.
- A workbench answers records, where it answered `Object`, `List<Object>` and `Map<String, Object>`: `positions()` is `List<Position>`, `orders()` `List<Order>`, `account()` `Account`, `deals()` `List<Deal>`, `events()` `List<Event>`, `quote()` `Quote` (null where there is none yet), `step()` `Candle` (null where the clock moves no further) and `bars()` `List<Candle>` (it was the rows). A record is a Java `record` whose components are camelCase (`position.priceOpen()`); a field the engine may leave out is null, a number it did not answer is `NaN`; an enumerated word is an enum with `UNKNOWN` for a word this version does not know and `wire()` back to the engine's text. `modify` and `close` take a `Position` or an `Order` as well as a ticket.
- The application's catalogue is on a new major line (5; it was 4), and a client refuses an application on another major line (`verifyCatalogue`): install the artifact that matches the application. In the new line a few arguments of `marketwatch_set_view`, `settings_set` and `settings_get` that served a market view Bentrix no longer offers were removed; the methods this SDK generates follow, and the application refuses a removed argument.

New:

- A tool is called by its required arguments: `b.strategy.envClose(env)`, `b.workspace.getState()`; the arguments object is how a call gives the optional ones.
- `mvn test` builds the client and runs its test programs (`pom.xml`). The client builds and runs on Java 21; the engine in your process (`net.bentrix.engine`) needs Java 22, which is the profile of `pom.xml` that Maven switches on from Java 22.
- `Bentrix.connect(name, key)` and `Discovery.discover(folder, name, key)`: a key is the bearer and nothing is paired. A key for another computer (`bxr_...`) is carried by the engine library's link. `connect` follows the account's agents folder when a signed-in Bentrix points at it (`Discovery.currentAgentsDir()`).

## Documentation

Every method, its arguments, the permission it needs and what it answers: **https://bentrix.net/en/docs/sdk/java/**

## Licence

MIT — see [LICENSE](https://github.com/bentrixhq/bentrix-java/blob/main/LICENSE). It covers this source code only: Bentrix's engine library (`libbentrix`) and the Bentrix application are Bentrix's own, under their own terms.
