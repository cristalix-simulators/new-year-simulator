# New Year economy

The balance of the whole game: what a player earns, what each rebirth costs, how long it takes and what every
upgrade, quest, wheel spin and battle pass level gives along the way.

`model.py` is the design: it reads the production configs in `configs/new-year` and plans the rebirth curve.
`apply.py` writes that design into the configs. It edits the files as text, keeps their formatting and line ends,
and running it twice changes nothing. Everything is plain config: every price and reward is a fixed number, the same
at every stage of the game, with no code that scales it.

```
python model.py --json model.json      # table and rows
python apply.py model.json             # rebirths, talents, worlds, tools, sleigh, elves, wheel, Santa, quests, pass
```

`rebirths.csv` is the rebirth table as a spreadsheet.

## Targets

| Target | Value |
| --- | --- |
| Active player reaches the last rebirth | about 5 weeks at 4 hours a day (140 hours of play) |
| Rebirths | 150, worlds open at rebirth 30 and 75 |
| Donor speed | x1.5 to x2 of a free player (x1.75 modelled) |
| Rebirth length | every rebirth takes longer than the one before, world changes included |

## Why players keep playing

The design follows the usual rules of idle and simulator games that hold players for weeks:

- **Short first loops.** The first rebirth takes 3 minutes and the first ten take under 7 minutes each. A new player
  learns the loop by doing it and gets the first rebirth bonus and talent point within minutes.
- **Always a next goal within reach.** Every rebirth gives a talent point, and tool, sleigh and elf upgrades restart
  each rebirth. Their fixed prices climb from a few dozen coins to two million, so at any stage the cheap levels are
  bought in the first minutes and a few dearer ones are the goal of the rebirth.
- **Milestones.** Every 10th rebirth gives rezonit, every 25th a patron key, rebirth 30 and 75 open a new world,
  rebirths 30, 75, 100, 125 and 150 ask for snowflakes, and rebirth 150 gives the Winter Laureate aura.
- **Rising effort.** Rebirths get longer on a smooth curve (`3 + 0.182 * (rebirth - 1) ^ 1.3` minutes), so the late
  game has more to upgrade per rebirth and a rebirth never feels shorter than the one before. A world change gives a
  jump in income, not a shorter rebirth.
- **Rewards that never go stale.** The wheel, quests, Santa and the battle pass give boosters, rezonit, catalysts and
  keys. A booster of +50 percent for 30 minutes is worth the same share of play at rebirth 5 and at rebirth 140, while
  fixed money, snowflakes or 160 paper go stale within a few rebirths.
- **Hourly and daily returns.** Hourly and daily wheels, hourly and daily battle pass quests and a 40 level pass sized
  for about 4 weeks at 4 hours a day.
- **The talent tree ends with the run.** 150 points fill the 65 node tree at the last rebirth. Strong branches come
  first and feel good early, the last keystones are a goal for the late game.

## How income is modelled

One gift needs a wrapping paper (1 paint + 5 to 40 paper by rarity, 8.4 paper on average) and a toy of the same rarity.
The loop is limited by the slowest of four flows: paper from the recycler, paint from flowers, manual crafting and gift
storage.

| Assumption | Value |
| --- | --- |
| Day and night cycle | 12 minutes, 4 of them night |
| Gifts sold by flight | 60 percent, the rest handed in at the sleigh |
| Manual crafts | 3 per minute plus gift elves |
| Warm up after a rebirth | 1.5 minutes without income |
| Pets, auras, artifacts, boosters by the last rebirth | +4.5 income for a free player, scaling linearly |
| Friends online | +10 percent |
| Tool and sleigh upgrades bought | the levels that cost about 3 percent of the money of the rebirth or less |
| Snowflakes | half for the snowflake gates, half for the elves |
| Donor | recycler x2, extra gift slots, donate auras and pets |

Average gift value by world: 674, 1 611, 3 596 money. The loop is limited by paper until rebirth 24 and by gift
storage after it (40 slots), which is where donate slots matter.

## Results

| | Before | After |
| --- | --- | --- |
| Rebirths | 90 | 150 |
| Free player, whole run | 42.3 hours | 141 hours |
| Donor, whole run | not modelled | 80.6 hours (x1.75) |
| World 1 / 2 / 3 | | 4.7 / 25.8 / 110.5 hours |
| Shortest and longest rebirth | 1.8 and 112 minutes | 3 and 125 minutes |

Before, the first 40 rebirths took 2 to 5 minutes each and then the time jumped, and the whole run took under 11 days
at 4 hours a day. Now every rebirth takes a little longer than the one before and the run takes 5 weeks.

### Selected rebirths

Old values are the original 90 rebirths by number (worlds opened at 20 and 47 then).

| Rebirth | World | Old cost | Old min | New cost | Upgrades | New min | Donor min | Hours so far |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | 1 | 1 150 | 1.9 | 3 140 | 1 414 | 3.0 | 1.8 | 0.1 |
| 5 | 1 | 8 000 | 2.5 | 13 200 | 6 315 | 4.1 | 2.3 | 0.3 |
| 10 | 1 | 23 850 | 3.2 | 41 600 | 16 324 | 6.2 | 3.3 | 0.7 |
| 20 | 1 | 93 150 | 5.4 | 151 000 | 59 808 | 11.4 | 5.7 | 2.2 |
| 30 | 1 | 583 700 | 8.7 | 338 000 | 179 337 | 17.5 | 9.2 | 4.7 |
| 31 | 2 | 634 250 | 8.9 | 957 000 | 357 793 | 18.2 | 9.5 | 5.0 |
| 50 | 2 | 5 253 100 | 19.4 | 2 440 000 | 1 231 883 | 31.7 | 17.5 | 12.9 |
| 75 | 2 | 29 322 700 | 57.6 | 6 280 000 | 2 920 416 | 52.0 | 29.2 | 30.4 |
| 76 | 3 | 32 365 850 | 62.1 | 14 500 000 | 6 744 165 | 53.0 | 29.8 | 31.3 |
| 90 | 3 | 82 524 800 | 111.6 | 23 900 000 | 8 072 218 | 65.4 | 37.1 | 45.2 |
| 100 | 3 | | | 29 600 000 | 13 127 989 | 76.6 | 43.8 | 57.1 |
| 125 | 3 | | | 48 400 000 | 25 568 806 | 99.1 | 57.6 | 94.1 |
| 150 | 3 | | | 84 000 000 | 36 102 807 | 124.7 | 73.5 | 140.9 |

Upgrades is the money a typical player spends on tool and sleigh levels during that rebirth, about 30 percent of all
the money of the rebirth at every stage. The rebirth price is the rest, and it never drops below 2 percent over the one
before.

### Rebirth rewards

Each rebirth sets the income, snowflake and harvest speed bonuses to:

- income `0.3 + 0.12r + 0.0012r²` (+4.05 at R25, +45.3 at R150)
- snowflakes `0.2 + 0.072r + 0.00072r²`
- harvest speed `0.1 + 0.035r`

Plus 1 talent point, rezonit every 10th rebirth (`2 + r / 25`), a patron key at 25, 50, 75, 100 and 125 and the Winter
Laureate aura at 150.

### Snowflake gates

A gate asks for half of the snowflakes a player earns during that rebirth.

| Rebirth | Snowflakes a minute | Gate |
| --- | --- | --- |
| 30 | 228 | 2 000 |
| 75 | 1 753 | 45 600 |
| 100 | 4 667 | 179 000 |
| 125 | 6 136 | 304 000 |
| 150 | 7 809 | 487 000 |

## Fixed prices

Tool and sleigh upgrades start over on every rebirth, and their prices are the same at every stage. Each upgrade climbs
geometrically from 25 money (100 for the first order slot) to 2 000 000 at its last level; all levels of the regular
tools and the sleigh cost 38.4 million together. Early on a player buys the first few levels of each upgrade, later the
cheap ones take a minute and the dear ones become the goal, and the whole set is within reach only near the end.

Elves spend snowflakes and are priced per world: the cheapest purchase is a quarter minute of snowflakes at the first
rebirth of the world and the whole set the elf half of the snowflakes of its last rebirth. Each rebirth in a world
affords a few more elves than the one before.

## Upgrades

### Tools

19 upgrades over 4 tools, 168 levels (61 before). Main stats have 10 levels (25, 75, 226 ... 666 000, 2 000 000),
chances and drops 8 (25, 118, 556 ... 424 000, 2 000 000).

| Tool | Upgrades |
| --- | --- |
| Regular shears | damage x1.1 to x3, attack speed x1.15 to x2.8, double drop 5 to 50 percent, snowflake drop x1.1 to x1.9, artifact drop 1.2 to 4 percent |
| Regular axe | strength 2 to 15, efficiency x1.15 to x3, critical drop 3 to 25 percent, snowflake drop x1.15 to x2.6, artifact drop 0.13 to 0.5 percent |
| Legendary shears | damage x2.25 to x4.5, attack speed x1.4 to x3.25, double drop 15 to 60 percent, snowflake drop x1.6 to x2.5, artifact drop 2.4 to 6 percent |
| Legendary axe | strength 3 to 20, efficiency x2.2 to x4, snowflake drop x1.7 to x3, artifact drop 0.25 to 0.6 percent |

Rebirth requirements on tool levels were removed: the prices already spread them over the game.

### Sleigh

37 levels (15 before), same prices as the tools; order slots 100, 1 190, 14 100, 168 000, 2 000 000.

| Upgrade | Levels |
| --- | --- |
| Order slots | 3, then 4 to 8 |
| Fuel tank | 125 to 400 |
| Fuel use | 0.95 to 0.6 |
| Flight speed | x1.05 to x1.5 |
| Precision | x1.1 to x1.8 |

### Talent tree

65 nodes (60 before), 150 points, the last one at the last rebirth. Side nodes have 2 ranks. Each of the 8 branches
ends in a keystone; branches 4 to 8 got one (Master of Materials, Tireless Courier, Elf Master, Flight Master,
Processing Master, +12 percent each).

| Branch | Stat | Notable / normal / keystone | Keystone cost |
| --- | --- | --- | --- |
| 1 | income | 48 / 16 / 96 percent | 5 |
| 2 | snowflakes | 36 / 12 / 84 percent | 5 |
| 3 | harvest speed | 18 / 6 / 48 percent | 4 |
| 4 | production | 6 / 2 / 12 percent | 3 |
| 5 | movement speed | 6 / 2 / 12 percent | 3 |
| 6 | elf energy recovery | 6 / 2 / 12 percent | 3 |
| 7 | sleigh (speed, order bonus, fuel) | 6 / 2 / 12 percent | 3 |
| 8 | processing and paper speed | 6 / 2 / 12 percent | 3 |

### Elves

| World | Cheapest purchase | Whole set |
| --- | --- | --- |
| 1 | 12 | 1 680 |
| 2 | 117 | 39 800 |
| 3 | 863 | 438 000 |

## Rewards

No reward gives money or snowflakes: boosters (+50 percent for 30 minutes), rezonit, catalysts and keys keep their
worth at every stage.

### Fortune wheel

10 sections on each wheel.

| Hourly | Weight | Daily | Weight |
| --- | --- | --- | --- |
| Profit booster | 16 | 2 profit boosters | 14 |
| Production booster | 14 | 2 production boosters | 12 |
| Harvest booster | 12 | 2 harvest boosters | 10 |
| Snowflake booster | 12 | 2 snowflake boosters | 10 |
| 2 profit boosters | 6 | 4 profit boosters | 4 |
| 2 snowflake boosters | 5 | 3 rezonit | 16 |
| 1 rezonit | 15 | 6 rezonit | 8 |
| 2 rezonit | 10 | 15 rezonit (jackpot) | 2 |
| 4 rezonit | 4 | Protection catalyst | 10 |
| Protection catalyst | 6 | Aura key | 2 |

### Santa

One reward pool for all locations: profit, production, harvest and snowflake boosters, 1 or 2 rezonit, rarely a
protection catalyst.

### Quests

Goals are minutes of income at the first rebirth of the world (rebirth 0, 30 and 75), rounded to two digits.

| Quests | World 1 | Worlds 2 and 3 |
| --- | --- | --- |
| 01 to 05, snowflakes | 0.25, 0.75, 1.5, 3, 6 minutes | 0.5, 1.5, 3, 6, 10 minutes |
| 06 to 09, money | 0.5, 1, 2, 4 minutes | 2, 5, 10, 20 minutes |

Rewards of 06 to 09 are a production, snowflake, harvest and profit booster instead of 10 to 25 snowflakes. Quest 13 gives a protection catalyst and 2 to 4 rezonit.

### Battle pass

40 levels of 500 XP. Hourly quests give up to 60 XP an hour (play 20 and 45 minutes, open a pet box), daily quests
400 XP (play 60 and 150 minutes, rebirth once, open 5 pet boxes), seasonal quests 500 XP each (rebirth 30, 75 and 150
times, play 20 and 50 hours, open 100 pet boxes). At 4 hours a day the pass ends in about 4 weeks, a little before the last rebirth.

| Levels | Free | Premium |
| --- | --- | --- |
| 1, 6, 11 ... | snowflake booster | 2 snowflake boosters |
| 2, 7, 12 ... | profit booster | 2 profit boosters |
| 3, 8, 13 ... | harvest booster | 2 harvest boosters |
| 4, 9, 14 ... | production booster | 2 production boosters |
| 5, 15, 35 | 1 to 4 rezonit | 3 to 6 rezonit |
| 10, 20, 30 | protection catalyst | aura key; patron summon key at 20; 2 aura keys at 30 |
| 25 | 3 rezonit | donate pet key |
| 40 | aura key | 2 patron summon keys |

Reward tooltips use generic texts per reward kind (`battle_pass.rewards.*`), the per level texts were removed.

## Code changes

| Repository | File | Change |
| --- | --- | --- |
| new-year | `rebirth/NewYearRebornHandler.java` | A rebirth resets only money and snowflakes. Before, it wiped donate keys, rezonit, catalysts and patron items |

core is not changed. Nothing was built or tested.

## Config changes

All in `configs`.

| File | Change |
| --- | --- |
| `new-year/rebirth/rebirth.yml` | 150 rebirths: prices, stats, snowflake gates, rezonit, patron keys, the aura; talents of the new keystones |
| `new-year/rebirth/rebirthUpgradeTree.yml` | Side nodes 2 ranks, keystone costs, 5 new keystones |
| `new-year/world.yml` | Worlds open at rebirth 30 and 75 (were 20 and 47) |
| `new-year/tool.yml` | All tool upgrades regenerated, rebirth requirements removed |
| `new-year/gift/giftDelivery.yml` | Sleigh slots and upgrades regenerated |
| `new-year/elf.yml` | Elf, slot and upgrade prices per world |
| `new-year/fortuneWheel.yml` | 10 sections per wheel: boosters, rezonit, catalyst, aura key |
| `new-year/event/santaEvent.yml` | One reward pool of boosters, rezonit and a rare catalyst |
| `new-year/quest.yml` | Goals by world income, rewards of 06 to 09 and 13 |
| `new-year/battlepass/*.yml` | 40 levels, play time, pet box and rebirth quests |
| `new-year/player.yml` | Gift inventory 30 to 40 |
| `new-year/toy/toyMachine.yml` | Removed `cooldown`, the code does not read it |
| `i18n/new_year/config/ru_RU.json` | Wheel section titles, battle pass reward texts |
| `i18n/newYear/sleigh/ru_RU.json` | Message for a hand in outside the night |

Unchanged on purpose: pet box prices (about a minute of income in their world), gift prices, recycler and wrapping
paper times (the model is built on them).

## Known issues and next steps

- Gift storage limits income from rebirth 25. It is the main donor lever; if free players feel capped, raise
  `inventoryBaseLimits.gift`.
- The snowflake income of the model is an estimate. After the first week compare the real snowflakes a minute and tune
  `snowflake_gate_share` and the elf budget.
- Reassess with real data after the first week: time per rebirth by world, share of flights, money from events.
