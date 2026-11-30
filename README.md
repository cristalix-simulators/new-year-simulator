# new-year-simulator

The New Year simulator for Cristalix, built on the simulator `core` (the `simulator-*` artifacts).

## Modules

| Module | What it is |
| --- | --- |
| `commons` | Data shared by the server and the client: game objects, payloads, i18n keys. Java 8. |
| `plugin` | The game server plugin (ShadowJar). Java 25. |
| `mod` | The client mod (Cristalix Bundler). Java 8. |
| `abuse-payload` | Messages between the game servers and the abuse service. |
| `abuse-service` | A standalone service for admin abuses: state, queue, cooldown, roll. Runs as `app.jar`. |

## Layout of the plugin

* `NewYearModule` wires everything. `registerBeans` is split into one method per feature
  (`registerPatron`, `registerSleigh`, `registerNature`, ...). Repeating tasks are started with `repeat(...)`, so
  `destroy()` cancels them all.
* Per-player cleanup lives in `NewYearPlayerSession` (leave and rebirth). A feature that keeps per-player state
  adds itself there.
* One-time perk donates extend `OneTimePerkDonateProcessor`; inventory page deletes extend
  `DeleteInventoryItemsListener`.
* The client UI helpers are in `mod/.../ui` (`NewYearMath`, the menu theme).

## Abuses

Admin events started with `/abuse` (permissions `simulator.abuse.start` and `simulator.abuse.stop`) or by the paid
roulette (donate `abuse-roulette`). Global abuses change a booster; arena abuses open a registration for a game
that runs on the game server (the snow sumo). The abuse service keeps the state in Mongo, enforces the cooldown and
queues roulette spins, so it works across realms. Everything is in the `newYear.abuse` config.

## Snow sumo

`abuse/event/sumo` holds the snow sumo. `SnowSumoService` runs a round on the game server: `SnowSumoArena` (map and shrinking platform),
`SnowSumoRound` (who plays and who is out), `SnowSumoMessenger` (notifications and full nicknames). Configured in
`newYear.snowSumo`; the arena stays off while `enabled` is false or the map is missing.

## Build and deploy

```
./gradlew build

./gradlew uploadToTest          # the plugin to the test server
./gradlew uploadServicesToTest  # the services
```

Configs live in the separate `configs` repository (`new-year/*.yml`, `i18n/newYear/**`). A service needs
`REALM_TYPE`, a unique `REALM_ID` and `CONFIG_DIR` in its environment.
