# new-year-simulator

The New Year simulator for Cristalix, built on the simulator `core` (the `simulator-*` artifacts).

## Modules

| Module | What it is |
| --- | --- |
| `commons` | Data shared by the server and the client: game objects, payloads, i18n keys. Java 8. |
| `client-commons` | Client code shared by both mods. Java 8. |
| `plugin` | The game server plugin (ShadowJar). Java 25. |
| `mod` | The client mod (Cristalix Bundler). Java 8. |
| `abuse-payload` | Messages between the game servers, the arena realm and the abuse service. |
| `event-commons` | Messages between the arena plugin and its mod. |
| `event-plugin` | The plugin of the arena realm, built on the core event plugin (multiarena). Java 25. |
| `event-mod` | The client mod of the arena realm, without the simulator huds and menus. Java 8. |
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
that runs on the arena realm (snow sumo, sleigh race, frost hydra). The abuse service keeps the state in Mongo, enforces the cooldown and
queues roulette spins, so it works across realms. Everything is in the `newYear.abuse` config.

## Arena realm

Arena events run on their own realm (`event-server`, `MULTIARENA_SERVER=true`). `ArenaEventService` (`plugin/.../abuse/event`) on a game server
keeps the registration, and when it closes sends the registered players to the abuse service. `ArenaService` there
gathers the lists of all servers and creates the arenas (`mtsw-new-year-event-<profile>`), more players than the
`maxPlayers` of an event are split into several. `NewYearArena` (`event-plugin/.../arena`) runs the life of a game: arrival, the game, the
outcomes to the abuse service, the way back to the server every player came from. The winners are announced on all
game servers, the rewards are given when a player is back. The minimum of players of an event is `minPlayers` of its
arena abuse.

Each event has one config in `new-year/event`: the game servers read the registration and the rewards, the arena realm
the game. Game servers read everything in that directory except `eventRealm.yml`, the arena realm also reads the
sleigh from the gift delivery config.

Every game is laid out like the arenas of the core and of alien: `<Name>Arena` registers `<Name>Module`, which wires
`<Name>Service`, the map, the listeners and the tasks; `<Name>ConfigModule` registers the configs.

## Snow sumo

`event-plugin/.../event/sumo`: `SnowSumoService` runs a round, `SnowSumoMap` is the map and the shrinking platform,
`SnowSumoRound` who plays and who is out. Configured in `newYear.snowSumo`.

## Sleigh race

`event-plugin/.../event/race`: players stand on a start platform (a zone of the map) during the countdown, the platform
disappears, and everybody flies through the same rings inside the box zone of the arena, the first to get `targetScore`
points wins. The sleigh is flown by the client with the keys and the camera of the gift delivery (`RaceManager`,
`RaceFlight`, `RaceHud` in `event-mod`); it reports its position, the server drops what cannot be real, carries the real
player to the sleigh and decides which rings were passed. `RaceTrack` makes a new closed loop of rings every race,
`SleighRaceMap` loads the map, `RaceRound` keeps the scores. Configured in `newYear.race`; the flight is the same for
everybody, player stats do not count.

## Frost hydra

`event-plugin/.../event/hydra`: `FrostHydraService` runs the arena, `FrostHydraFight` the fight, the attacks and the parts
of the fight are in classes of their own, the huds in `event-mod`. Configured in `newYear.frostHydra`.

## Build and deploy

```
./gradlew build

./gradlew uploadToTest          # the plugin to the test server
./gradlew uploadServicesToTest  # the services
```

Configs live in the separate `configs` repository (`new-year/*.yml`, `i18n/newYear/**`). A service needs
`REALM_TYPE`, a unique `REALM_ID` and `CONFIG_DIR` in its environment.
