"""Economy model of the New Year simulator.

Holds the economy design (rebirth count, world unlocks, rebirth stats, talent tree, upgrade price shares, time per
rebirth) and estimates the income of a typical player at every rebirth from the production configs, then derives
the rebirth prices. apply.py writes the result into the configs.

    python model.py [--configs ../../../configs/new-year] [--json model.json]

The model is a steady state one: a player who plays actively keeps the whole production loop busy
(trees -> wood -> paper, flowers -> paint, paper + paint -> wrapping paper, wrapping paper + toy -> gift -> money).
"""
from __future__ import annotations

import argparse
import json
import math
from dataclasses import dataclass, field
from pathlib import Path

import yaml

RARITIES = ["COMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC"]

REBIRTHS = 150
WORLD_UNLOCKS = {1: 0, 2: 30, 3: 75}
# Rebirths that also ask for snowflakes: world entries and every 25th from rebirth 100.
SNOWFLAKE_GATES = (30, 75, 100, 125, 150)

ASSUMPTIONS = {
    # Minutes of a day and night cycle; gifts are handed in or flown only at night.
    "cycle_minutes": 12.0,
    "night_minutes": 4.0,
    # Share of gifts sold in a flight (full price and the flight bonus); the rest is handed in at the sleigh.
    "flight_share": 0.6,
    # Gifts a player crafts by hand per minute, plus what gift elves add once bought.
    "manual_crafts_per_minute": 3.0,
    # Minutes after a rebirth before the loop runs at full speed again: tools, elves, first crafts.
    "ramp_minutes": 1.5,
    # Income bonus of pets, artifacts and auras of a free player, reached linearly by the last rebirth.
    "free_extra_income_at_end": 4.5,
    # Average share of online friends bonus (0.05 per friend).
    "friends_income": 0.10,
    # Snowflake drop multiplier of a partly upgraded axe.
    "axe_snowflake_drop": 1.5,
    # Share of the snowflakes of a rebirth that the snowflake gates ask for; the rest pays the elves.
    "snowflake_gate_share": 0.5,
    # A typical player buys the tool and sleigh levels that cost about this share of the money of a rebirth or less:
    # all of those under half of it, none of those over twice of it, a part of those between.
    "upgrade_buy_share": 0.03,
}

# Minutes of active play to earn each rebirth: 3 + growth * (rebirth - 1) ^ 1.3, the growth set so the whole run
# takes TOTAL_HOURS. Every rebirth takes longer than the one before, world changes included.
TARGET_FIRST_MINUTES = 3.0
TARGET_POWER = 1.3
TOTAL_HOURS = 140.0
TARGET_GROWTH = ((TOTAL_HOURS * 60 - REBIRTHS * TARGET_FIRST_MINUTES)
                 / sum((r - 1) ** TARGET_POWER for r in range(1, REBIRTHS + 1)))


def rebirth_stats(rebirth: int) -> dict[str, float]:
    """Absolute stats of a rebirth level: the level replaces the one before."""
    return {
        "income-bonus": round(0.3 + 0.12 * rebirth + 0.0012 * rebirth ** 2, 2),
        "snowflake-bonus": round(0.2 + 0.072 * rebirth + 0.00072 * rebirth ** 2, 2),
        "harvest-speed": round(0.1 + 0.035 * rebirth, 2),
    }


# Talent tree: a start node and eight branches. Each branch has two notables, a normal node between them, four side
# nodes of two ranks and a keystone. All nodes cost 150 points, one point a rebirth.
TALENT_BRANCHES = [
    # stat names of nodes 1..7 of the branch, notable / normal / keystone values, keystone cost
    {"id": 1, "stat": "income-bonus", "notable": 0.48, "normal": 0.16, "keystone": 0.96, "keystone_cost": 5},
    {"id": 2, "stat": "snowflake-bonus", "notable": 0.36, "normal": 0.12, "keystone": 0.84, "keystone_cost": 5},
    {"id": 3, "stat": "harvest-speed", "notable": 0.18, "normal": 0.06, "keystone": 0.48, "keystone_cost": 4},
    {"id": 4, "stat": "production-bonus", "notable": 0.06, "normal": 0.02, "keystone": 0.12, "keystone_cost": 3},
    {"id": 5, "stat": "speed", "notable": 0.06, "normal": 0.02, "keystone": 0.12, "keystone_cost": 3},
    {"id": 6, "stat": "energy-recovery", "notable": 0.06, "normal": 0.02, "keystone": 0.12, "keystone_cost": 3},
    {"id": 7, "stat": "sleigh-speed", "notable": 0.06, "normal": 0.02, "keystone": 0.12, "keystone_cost": 3},
    {"id": 8, "stat": "processing-speed", "notable": 0.06, "normal": 0.02, "keystone": 0.12, "keystone_cost": 3},
]
# Stats of branch nodes that differ from the branch stat (node id -> stat), kept from the original tree.
TALENT_STAT_OVERRIDES = {
    "703": "sleigh-order-bonus", "704": "sleigh-fuel-capacity", "705": "sleigh-fuel-efficiency",
    "706": "sleigh-order-speed", "707": "sleigh-order-bonus",
    "803": "paper-production-speed", "804": "paper-production-speed", "806": "paper-production-speed",
}
SIDE_RANKS = 2


def talent_nodes() -> list[dict]:
    """Nodes with id, cost per rank, ranks and stats per rank, in the order a typical player buys them."""
    nodes = [{"id": "1", "kind": "START", "costs": [1], "stat": "income-bonus", "value": 0.08}]
    for branch in TALENT_BRANCHES:
        b = branch["id"]
        def node(index, kind, costs, value):
            node_id = f"{b}0{index}"
            return {"id": node_id, "kind": kind, "costs": costs, "value": value,
                    "stat": TALENT_STAT_OVERRIDES.get(node_id, branch["stat"])}
        nodes += [node(1, "NOTABLE", [3], branch["notable"]), node(2, "NORMAL", [1], branch["normal"]),
                  node(3, "NOTABLE", [3], branch["notable"])]
        nodes += [node(i, "NORMAL", [1] * SIDE_RANKS, branch["normal"]) for i in range(4, 8)]
        nodes.append(node(8, "KEYSTONE", [branch["keystone_cost"]], branch["keystone"]))
    return nodes


def buy_order(nodes: list[dict]) -> list[dict]:
    """Income first, then processing, snowflakes and the rest, each branch from its root."""
    order = [1, 8, 2, 4, 3, 7, 6, 5]
    by_branch = {b: [n for n in nodes if n["id"] != "1" and n["id"].startswith(str(b))] for b in order}
    return [nodes[0]] + [n for b in order for n in by_branch[b]]


# Tool upgrades: (tool, upgrade, format, initial value, values of the levels). Prices come from upgrade_prices.
TOOL_UPGRADES = [
    ("regular-shears", "damage", "MULTIPLIER", 1.0, [1.1, 1.25, 1.4, 1.6, 1.8, 2.0, 2.25, 2.5, 2.75, 3.0]),
    ("regular-shears", "attack-speed", "MULTIPLIER", 1.0, [1.15, 1.3, 1.45, 1.6, 1.8, 2.0, 2.2, 2.4, 2.6, 2.8]),
    ("regular-shears", "double-drop", "PERCENT", 0.0, [0.05, 0.1, 0.15, 0.2, 0.25, 0.3, 0.4, 0.5]),
    ("regular-shears", "snowflake-drop", "MULTIPLIER", 1.0, [1.1, 1.2, 1.3, 1.4, 1.5, 1.6, 1.75, 1.9]),
    ("regular-shears", "artifact-drop", "PERCENT", 0.01, [0.012, 0.014, 0.016, 0.02, 0.024, 0.028, 0.032, 0.04]),
    ("regular-axe", "strength", "NUMBER", 1, [2, 3, 4, 5, 6, 7, 8, 10, 12, 15]),
    ("regular-axe", "efficiency", "MULTIPLIER", 1.0, [1.15, 1.3, 1.45, 1.6, 1.8, 2.0, 2.25, 2.5, 2.75, 3.0]),
    ("regular-axe", "critical-drop", "PERCENT", 0.0, [0.03, 0.06, 0.09, 0.12, 0.15, 0.18, 0.21, 0.25]),
    ("regular-axe", "snowflake-drop", "MULTIPLIER", 1.0, [1.15, 1.3, 1.5, 1.7, 1.9, 2.1, 2.35, 2.6]),
    ("regular-axe", "artifact-drop", "PERCENT", 0.001, [0.0013, 0.0016, 0.002, 0.0025, 0.003, 0.0035, 0.004, 0.005]),
    ("legendary-shears", "damage", "MULTIPLIER", 2.0, [2.25, 2.5, 2.75, 3.0, 3.25, 3.5, 3.75, 4.0, 4.25, 4.5]),
    ("legendary-shears", "attack-speed", "MULTIPLIER", 1.25, [1.4, 1.55, 1.7, 1.9, 2.1, 2.3, 2.5, 2.75, 3.0, 3.25]),
    ("legendary-shears", "double-drop", "PERCENT", 0.1, [0.15, 0.2, 0.25, 0.3, 0.35, 0.4, 0.5, 0.6]),
    ("legendary-shears", "snowflake-drop", "MULTIPLIER", 1.5, [1.6, 1.7, 1.8, 1.9, 2.0, 2.15, 2.3, 2.5]),
    ("legendary-shears", "artifact-drop", "PERCENT", 0.02, [0.024, 0.028, 0.032, 0.036, 0.04, 0.045, 0.05, 0.06]),
    ("legendary-axe", "strength", "NUMBER", 2, [3, 4, 5, 6, 8, 10, 12, 14, 17, 20]),
    ("legendary-axe", "efficiency", "MULTIPLIER", 2.0, [2.2, 2.4, 2.6, 2.8, 3.0, 3.2, 3.4, 3.6, 3.8, 4.0]),
    ("legendary-axe", "snowflake-drop", "MULTIPLIER", 1.5, [1.7, 1.9, 2.1, 2.3, 2.5, 2.7, 2.85, 3.0]),
    ("legendary-axe", "artifact-drop", "PERCENT", 0.002, [0.0025, 0.003, 0.0035, 0.004, 0.0045, 0.005, 0.0055, 0.006]),
]
# Sleigh upgrades: values of the levels; the base is in giftDelivery.yml (3 slots, a 100 tank, 1 for the rest).
SLEIGH_UPGRADES = {
    "slotUpgrades": [4, 5, 6, 7, 8],
    "capacityUpgrades": [125, 150, 180, 215, 255, 300, 350, 400],
    "efficiencyUpgrades": [0.95, 0.9, 0.85, 0.8, 0.75, 0.7, 0.65, 0.6],
    "speedUpgrades": [1.05, 1.1, 1.15, 1.2, 1.27, 1.35, 1.42, 1.5],
    "precisionUpgrades": [1.1, 1.2, 1.3, 1.4, 1.5, 1.6, 1.7, 1.8],
}
# Upgrade prices are fixed, the same at every stage: each upgrade climbs geometrically from the first price to the last.
# Cheap levels are bought within the first minutes of any rebirth, the last ones only pay off late in the game.
UPGRADE_FIRST_PRICE = 25
UPGRADE_LAST_PRICE = 2_000_000
SLOT_FIRST_PRICE = 100


def upgrade_prices(levels: int, first: float = UPGRADE_FIRST_PRICE) -> list[int]:
    growth = (UPGRADE_LAST_PRICE / first) ** (1 / max(1, levels - 1))
    return [nice(first * growth ** i) for i in range(levels)]


def all_upgrade_prices() -> list[int]:
    """Every level of the regular tools and the sleigh, which start over on every rebirth."""
    prices = [price for tool, _, _, _, values in TOOL_UPGRADES if tool.startswith("regular")
              for price in upgrade_prices(len(values))]
    for key, values in SLEIGH_UPGRADES.items():
        prices += upgrade_prices(len(values), SLOT_FIRST_PRICE if key == "slotUpgrades" else UPGRADE_FIRST_PRICE)
    return prices


def target_minutes(rebirth: int) -> float:
    return TARGET_FIRST_MINUTES + TARGET_GROWTH * (rebirth - 1) ** TARGET_POWER


def nice(value: float) -> int:
    """Rounds to three significant digits, so prices read well."""
    if value <= 0:
        return 0
    if value < 10:
        return max(1, int(round(value)))
    digits = int(math.floor(math.log10(value))) - 2
    step = 10 ** max(0, digits)
    return int(round(value / step) * step)


def load(path: Path):
    class Loader(yaml.SafeLoader):
        pass

    Loader.add_multi_constructor("!", lambda loader, suffix, node: None)
    with path.open(encoding="utf-8") as stream:
        return yaml.load(stream, Loader=Loader)


def seconds(value: str) -> float:
    """PT1.5S / PT10M style durations."""
    value = value.upper().removeprefix("PT")
    total, number = 0.0, ""
    for char in value:
        if char.isdigit() or char == ".":
            number += char
            continue
        total += float(number) * {"H": 3600, "M": 60, "S": 1}[char]
        number = ""
    return total


@dataclass
class Configs:
    root: Path
    gifts: dict = field(init=False)
    toys: dict = field(init=False)
    machine: dict = field(init=False)
    wrapping: dict = field(init=False)
    flowers: dict = field(init=False)
    wood: dict = field(init=False)
    player: dict = field(init=False)
    delivery: dict = field(init=False)
    snowflakes: dict = field(init=False)
    elf: dict = field(init=False)
    rebirth: dict = field(init=False)

    def __post_init__(self):
        self.gifts = load(self.root / "gift/gift.yml")["newYear"]["gift"]
        self.toys = load(self.root / "toy/toy.yml")["newYear"]["toy"]
        self.machine = load(self.root / "toy/toyMachine.yml")["newYear"]["toyMachine"]
        self.wrapping = load(self.root / "wrappingPaper/wrappingPaperCraft.yml")["newYear"]["wrappingPaperCraft"]
        self.flowers = load(self.root / "flower/flower.yml")["newYear"]["flower"]
        self.wood = load(self.root / "tree/wood.yml")["newYear"]["wood"]
        self.player = load(self.root / "player.yml")["simulator"]["player"]
        self.delivery = load(self.root / "gift/giftDelivery.yml")["newYear"]["giftDelivery"]
        self.snowflakes = load(self.root / "snowflakes.yml")["newYear"]["snowflakes"]
        self.elf = load(self.root / "elf.yml")["newYear"]["elf"]
        self.rebirth = load(self.root / "rebirth/rebirth.yml")["simulator"]["rebirth"]


class Model:
    def __init__(self, configs: Configs):
        self.c = configs
        chances = configs.machine["regularRarityChances"]
        total = sum(chances.values())
        self.toy_odds = {rarity: chances.get(rarity, 0) / total for rarity in RARITIES}
        self.recipes = {name.split("-")[0].upper(): r for r in configs.wrapping["recipes"]
                        for name in [r["resultName"]]}
        self.paper_seconds = seconds(configs.wood["woods"][0]["recycleDuration"])
        self.flower_seconds = {f["rarity"]: seconds(f["recycleDuration"]) for f in configs.flowers["flowers"]}
        self.talents = buy_order(talent_nodes())
        self.upgrade_prices = all_upgrade_prices()

    @staticmethod
    def world(rebirth: int) -> int:
        return max(world for world, unlock in WORLD_UNLOCKS.items() if rebirth >= unlock)

    @staticmethod
    def rebirth_stat(rebirth: int, name: str) -> float:
        return rebirth_stats(rebirth).get(name, 0.0) if rebirth > 0 else 0.0

    def talent_stat(self, points: int, name: str) -> float:
        total, spent = 0.0, 0
        for node in self.talents:
            for cost in node["costs"]:
                if spent + cost > points:
                    return total
                spent += cost
                if node["stat"] == name:
                    total += node["value"]
        return total

    def gift_value(self, world: int) -> float:
        """Expected price of a crafted gift of this world before the income bonus."""
        conditions = self.c.toys["conditions"]
        condition_total = sum(conditions.values())
        bonuses = self.c.gifts["priceBonuses"]
        condition_bonus = sum(conditions[k] / condition_total * bonuses["condition"].get(k, 0) for k in conditions)
        weight = (self.c.toys["minWeight"] + self.c.toys["maxWeight"]) / 2
        weight_bonus = weight * bonuses["weight"]["bonusPerKg"]
        value = 0.0
        for gift in self.c.gifts["gifts"]:
            level = next(level for level in gift["levels"] if level["level"] == world)
            value += self.toy_odds[gift["rarity"]] * (level["minPrice"] + level["maxPrice"]) / 2
        return value * (1 + condition_bonus + weight_bonus)

    def delivery_factor(self) -> float:
        sleigh = self.c.delivery["sleigh"]
        share = ASSUMPTIONS["flight_share"]
        return share * (1 + sleigh.get("regularFlightBonus", 0.10)) + (1 - share) * sleigh.get("handInShare", 0.7)

    def paper_per_gift(self) -> float:
        return sum(self.toy_odds[r] * self.recipes[r]["paperAmount"] for r in RARITIES)

    def gifts_per_minute(self, processing_bonus: float = 0.0, recycler_x2: bool = False,
                         gift_slots: int | None = None) -> dict:
        processing = (1 + processing_bonus) * (2 if recycler_x2 else 1)
        paper_limit = 60 / (self.paper_per_gift() * self.paper_seconds / processing)
        paint_seconds = sum(self.toy_odds[r] * self.flower_seconds[r] for r in RARITIES) / processing
        paint_limit = 60 / paint_seconds
        craft_limit = ASSUMPTIONS["manual_crafts_per_minute"] + self.gift_elves_per_minute()
        raw = min(paper_limit, paint_limit, craft_limit)
        slots = gift_slots if gift_slots is not None else self.c.player["inventoryBaseLimits"]["gift"]
        cycle, night = ASSUMPTIONS["cycle_minutes"], ASSUMPTIONS["night_minutes"]
        sold_per_cycle = min(raw * cycle, slots + raw * night)
        return {
            "raw": raw,
            "sold": sold_per_cycle / cycle,
            "bottleneck": "storage" if sold_per_cycle < raw * cycle else
            min((paper_limit, "paper"), (paint_limit, "paint"), (craft_limit, "craft"))[1],
        }

    def gift_elves_per_minute(self) -> float:
        energy = self.c.elf["energy"]
        section = self.c.elf["locations"][0]["sections"]["GIFTS"]
        best_energy = min(level["value"] for level in section["upgrades"]["ENERGY_EFFICIENCY"]["levels"])
        typical_energy = (section["energyPerCycle"] + best_energy) / 2
        return energy["regenerationPerMinute"] / typical_energy

    def snowflakes_per_minute(self, rebirth: int) -> float:
        """Snowflakes of the wood and flowers the loop needs, plus a third more wood chopped for the snowflakes."""
        world = self.world(rebirth)
        flow = self.gifts_per_minute(self.talent_stat(rebirth, "processing-speed"))
        trees = self.c.snowflakes["trees"][world]
        wood = flow["raw"] * self.paper_per_gift() * 4 / 3
        from_wood = wood / trees["woodRequired"] * trees["snowflakesPerReward"] * ASSUMPTIONS["axe_snowflake_drop"]
        flowers = self.c.snowflakes["flowers"][world]
        weights = {f["rarity"]: f["spawnWeight"] for f in self.c.flowers["flowers"]}
        total_weight = sum(weights.values())
        per_flower = sum(weights[r] / total_weight * (flowers[r]["min"] + flowers[r]["max"]) / 2 for r in RARITIES)
        multiplier = (1 + self.rebirth_stat(rebirth, "snowflake-bonus") + self.talent_stat(rebirth, "snowflake-bonus")
                      + ASSUMPTIONS["free_extra_income_at_end"] * 0.8 * rebirth / REBIRTHS)
        return (from_wood + flow["raw"] * per_flower) * multiplier

    def income_multiplier(self, rebirth: int, donor: bool = False) -> float:
        extra = ASSUMPTIONS["free_extra_income_at_end"] * rebirth / REBIRTHS
        if donor:
            extra += 6.0 * rebirth / REBIRTHS + 2.0
        return (1 + self.rebirth_stat(rebirth, "income-bonus") + self.talent_stat(rebirth, "income-bonus")
                + extra + ASSUMPTIONS["friends_income"])

    def income_per_minute(self, rebirth: int, donor: bool = False) -> dict:
        world = self.world(rebirth)
        processing = self.talent_stat(rebirth, "processing-speed")
        flow = self.gifts_per_minute(processing, recycler_x2=donor,
                                     gift_slots=None if not donor else self.c.player["inventoryBaseLimits"]["gift"] + 30)
        multiplier = self.income_multiplier(rebirth, donor)
        toy_price = self.c.machine["toyPrices"][world]
        per_gift = self.gift_value(world) * self.delivery_factor() * multiplier - toy_price
        return {"world": world, "multiplier": multiplier, "gifts": flow["sold"], "bottleneck": flow["bottleneck"],
                "money": flow["sold"] * per_gift}

    def plan(self) -> list[dict]:
        """Rebirth prices: the money of a rebirth's play time, less what a typical player spends on upgrades."""
        current = {level["rebirth"]: level for level in self.c.rebirth["levels"]}
        rows, total_minutes, total_donor = [], 0.0, 0.0
        for rebirth in range(1, REBIRTHS + 1):
            state = self.income_per_minute(rebirth - 1)
            donor = self.income_per_minute(rebirth - 1, donor=True)
            earning = max(0.5, target_minutes(rebirth) - ASSUMPTIONS["ramp_minutes"])
            budget = state["money"] * earning
            upgrades = self.upgrade_spend(budget)
            cost = nice(max(budget - upgrades, rows[-1]["cost"] * 1.02 if rows else 0))
            spent = cost + upgrades
            minutes = spent / state["money"] + ASSUMPTIONS["ramp_minutes"]
            donor_minutes = spent / donor["money"] + ASSUMPTIONS["ramp_minutes"]
            total_minutes += minutes
            total_donor += donor_minutes
            snowflakes = self.snowflakes_per_minute(rebirth - 1)
            old = current.get(rebirth)
            rows.append({
                "rebirth": rebirth,
                "world": state["world"],
                "cost": cost,
                "upgrades": upgrades,
                "minutes": minutes,
                "total_hours": total_minutes / 60,
                "donor_minutes": donor_minutes,
                "donor_total_hours": total_donor / 60,
                "multiplier": state["multiplier"],
                "gifts_per_minute": state["gifts"],
                "bottleneck": state["bottleneck"],
                "money_per_minute": state["money"],
                "money_per_hour": state["money"] * 60,
                "donor_money_per_hour": donor["money"] * 60,
                "snowflakes_per_minute": snowflakes,
                "snowflake_gate": nice(snowflakes * minutes * ASSUMPTIONS["snowflake_gate_share"])
                if rebirth in SNOWFLAKE_GATES else None,
                "configured_cost": old["mainRequirement"]["value"] if old else None,
            })
        return rows

    def upgrade_spend(self, budget: float) -> float:
        """Money a typical player spends on tool and sleigh levels during a rebirth with this much money."""
        limit = budget * ASSUMPTIONS["upgrade_buy_share"]
        return sum(price * min(1.0, max(0.0, 0.5 + math.log(limit / price) / math.log(4)))
                   for price in self.upgrade_prices)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--configs", default=str(Path(__file__).resolve().parents[3] / "configs" / "new-year"))
    parser.add_argument("--json")
    args = parser.parse_args()
    model = Model(Configs(Path(args.configs)))
    rows = model.plan()
    print("world gift value:", {w: round(model.gift_value(w)) for w in (1, 2, 3)},
          "delivery factor:", round(model.delivery_factor(), 3), "paper/gift:", round(model.paper_per_gift(), 2))
    print("talent points:", sum(sum(n["costs"]) for n in model.talents),
          "all upgrade levels:", f"{sum(model.upgrade_prices):,}")
    print(f"{'R':>3} {'W':>2} {'cost':>14} {'upgrades':>11} {'min':>6} {'hours':>6} {'donor':>6} {'mult':>6} "
          f"{'g/min':>5} {'money/h':>14} {'snow/min':>9} limit")
    for r in rows:
        print(f"{r['rebirth']:>3} {r['world']:>2} {r['cost']:>14,} {r['upgrades']:>11,} {r['minutes']:>6.1f} "
              f"{r['total_hours']:>6.1f} "
              f"{r['donor_minutes']:>6.1f} {r['multiplier']:>6.2f} {r['gifts_per_minute']:>5.2f} "
              f"{r['money_per_hour']:>14,.0f} {r['snowflakes_per_minute']:>9,.0f} {r['bottleneck']}")
    if args.json:
        Path(args.json).write_text(json.dumps({
            "rows": rows,
            "assumptions": ASSUMPTIONS,
            "upgrade_prices_total": sum(model.upgrade_prices),
            "target": {"first": TARGET_FIRST_MINUTES, "growth": TARGET_GROWTH, "power": TARGET_POWER},
        }, indent=1), encoding="utf-8")


if __name__ == "__main__":
    main()
