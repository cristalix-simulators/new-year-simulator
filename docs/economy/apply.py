"""Writes the economy of model.py into the configs, keeping the formatting of the files it touches.

    python model.py --json model.json
    python apply.py model.json [--configs ../../../configs]

Every value is fixed and the same at every stage of the game. Upgrades that start over on rebirth climb from cheap
levels bought in the first minutes to levels that only pay off late. Rewards are boosters, rezonit, catalysts and keys,
which are worth the same share of play at any rebirth, instead of money or snowflakes that go stale.
"""
from __future__ import annotations

import argparse
import json
import re
from pathlib import Path

import model as m


class Text:
    """A config file edited as text with LF line ends, written back with its own line ends."""

    def __init__(self, path: Path):
        self.path = path
        raw = path.read_bytes().decode("utf-8")
        self.crlf = "\r\n" in raw
        self.text = raw.replace("\r\n", "\n")

    def replace(self, old: str, new: str, count: int = 1):
        found = self.text.count(old)
        if found != count:
            raise ValueError(f"{self.path.name}: expected {count} of {old[:60]!r}, found {found}")
        self.text = self.text.replace(old, new)

    def save(self):
        text = self.text.replace("\n", "\r\n") if self.crlf else self.text
        self.path.write_bytes(text.encode("utf-8"))


def block_end(text: str, start: int, indent: int) -> int:
    """Index of the first line after start that is indented by at most indent spaces."""
    pattern = re.compile(r"^ {0,%d}\S" % indent, re.M)
    match = pattern.search(text, start)
    return match.start() if match else len(text)


def goal(value: float) -> int:
    """Two significant digits, so a quest goal reads as a round number."""
    step = 10 ** max(0, len(str(int(value))) - 2)
    return max(1, int(round(value / step)) * step)


def spaced(value: int) -> str:
    return f"{value:,}".replace(",", " ")


def number(value: float) -> str:
    return str(int(value)) if float(value).is_integer() else repr(round(value, 6))


class Economy:
    def __init__(self, data: dict):
        self.rows = data["rows"]

    def at_entry(self, world: int) -> dict:
        return self.rows[m.WORLD_UNLOCKS[world]]


def game_object(name: str, quantity: int, reward_id: str | None = None) -> list[str]:
    lines = ["- type: game-object"]
    if reward_id:
        lines.append(f"  id: {reward_id}")
    return lines + [f"  name: {name}", f"  quantity: {quantity}"]


def indent(lines: list[str], spaces: int) -> str:
    return "".join(" " * spaces + line + "\n" for line in lines)


# ---------------------------------------------------------------------------------------------------------- rebirth

def write_rebirth(root: Path, economy: Economy):
    path = Text(root / "new-year/rebirth/rebirth.yml")
    text = path.text
    start = text.index("    levels:\n")
    end = text.index("    talentNodes:\n")
    out = ["    levels:"]
    for row in economy.rows:
        r = row["rebirth"]
        out += [f"      - rebirth: {r}",
                "        mainRequirement:",
                "          type: resource",
                f"          id: rebirth-{r}-requirement",
                "          resourceName: money",
                f"          value: {row['cost']}"]
        if row["snowflake_gate"]:
            out += ["        requirements:",
                    "          - type: resource",
                    f"            id: rebirth-{r}-snowflake-goal",
                    "            resourceName: snowflakes",
                    f"            value: {row['snowflake_gate']}"]
        else:
            out.append("        requirements: []")
        out.append("        rewards:")
        for stat, value in m.rebirth_stats(r).items():
            short = {"income-bonus": "income", "snowflake-bonus": "snowflakes", "harvest-speed": "harvest"}[stat]
            out += ["          - type: stat",
                    f"            id: rebirth-{r}-{short}",
                    "            stat:",
                    "              type: percent",
                    f"              name: {stat}",
                    f"              value: {value}"]
        if r % 10 == 0 and r != m.REBIRTHS:
            out += ["          - type: game-object",
                    f"            id: rebirth-{r}-rezonit",
                    "            name: rezonit",
                    f"            quantity: {2 + r // 25}"]
        if r % 25 == 0 and r != m.REBIRTHS:
            out += ["          - type: donate",
                    f"            id: rebirth-{r}-patron-keys",
                    "            productId: patron-key",
                    "            count: 1",
                    "            display: ${simulator.donate.displays.patron-key}"]
        if r == m.REBIRTHS:
            out += ["          - type: game-object",
                    f"            id: rebirth-{r}-winter-laureate",
                    "            name: winter-laureate",
                    "            quantity: 1"]
        out.append("")
    nodes = ["    talentNodes:"]
    for node in m.talent_nodes():
        nodes += [f"      '{node['id']}':",
                  "        rewards:",
                  "          - type: stat",
                  f"            id: rebirth-talent-{'start' if node['id'] == '1' else node['id']}",
                  "            stat:",
                  "              type: percent",
                  f"              name: {node['stat']}",
                  f"              value: {node['value']}"]
    path.text = text[:start] + "\n".join(out) + "\n" + "\n".join(nodes) + "\n"
    path.save()


KEYSTONES = {
    4: ("Мастер материалов", "к количеству добываемой древесины и цветов", "materials.png?v=2237940ea3ee", [0, 805]),
    5: ("Неутомимый курьер", "к скорости передвижения игрока", "courier-speed.png?v=bff7f90f4608", [-569, 569]),
    6: ("Мастер эльфов", "к скорости восстановления энергии эльфов", "elves.png?v=55fd60f6c493", [-805, 0]),
    7: ("Мастер полетов", "к скорости полета саней", "sleigh.png?v=d000ca43e811", [-569, -569]),
    8: ("Мастер переработки", "к скорости переработки", "processing.png?v=a9aee1cc345e", [569, 569]),
}


def write_talent_tree(root: Path):
    path = Text(root / "new-year/rebirth/rebirthUpgradeTree.yml")
    nodes = {n["id"]: n for n in m.talent_nodes()}
    text = path.text
    for node_id, node in nodes.items():
        match = re.search(r"^          - nodeId: '%s'\n" % node_id, text, re.M)
        if not match:
            continue
        end = block_end(text, match.end(), 10)
        block = text[match.start():end]
        ranks = len(node["costs"])
        block = re.sub(r"rankCosts: \[[\d, ]+\]", "rankCosts: [%s]" % ", ".join(map(str, node["costs"])), block)
        block = re.sub(r"maxRank: \d+", f"maxRank: {ranks}", block)
        if ranks > 1 and " за уровень'" not in block:
            block = re.sub(r"(description: '[^']*)'", r"\1 за уровень'", block)
        text = text[:match.start()] + block + text[end:]
    added = []
    for branch, (title, effect, icon, pos) in KEYSTONES.items():
        node_id = f"{branch}08"
        if f"nodeId: '{node_id}'" in text:
            continue
        value = round(nodes[node_id]["value"] * 100)
        added += [f"          - nodeId: '{node_id}'",
                  f"            rankCosts: [{nodes[node_id]['costs'][0]}]",
                  "            kind: KEYSTONE",
                  f"            pos: [{pos[0]}, {pos[1]}]",
                  "            size: 88",
                  "            maxRank: 1",
                  f"            parents: ['{branch}03']",
                  f"            title: {title}",
                  f"            description: '§a+{value}% §7{effect}'",
                  f"            iconTexture: ${{simulator.storage}}/new-year/upgrade/icons/{icon}",
                  "            iconScale: 0.7"]
    if added:
        index = text.index("        buttons:\n")
        text = text[:index] + "\n".join(added) + "\n" + text[index:]
    path.text = text
    path.save()


def write_worlds(root: Path):
    path = Text(root / "new-year/world.yml")
    for world, unlock in m.WORLD_UNLOCKS.items():
        if world == 1:
            continue
        path.text = re.sub(r"(id: ny-world-%d-access\n\s+type: rebirth\n\s+value: )\d+" % world,
                           lambda match: match.group(1) + str(unlock), path.text)
    path.save()


# ---------------------------------------------------------------------------------------------------------- upgrades

def write_tools(root: Path):
    path = Text(root / "new-year/tool.yml")
    text = path.text
    for tool, upgrade, _, initial, values in m.TOOL_UPGRADES:
        tool_at = text.index(f"      - name: {tool}\n")
        tool_end = block_end(text, tool_at + 10, 6)
        upgrade_at = text.index(f"          {upgrade}:\n", tool_at, tool_end)
        initial_at = text.index("            initialValue:", upgrade_at)
        end = block_end(text, initial_at + 10, 10)
        while text[end - 2:end] == "\n\n":
            end -= 1
        lines = [f"            initialValue: {number(initial)}", "            levels:"]
        for level, (value, price) in enumerate(zip(values, m.upgrade_prices(len(values))), start=1):
            lines += [f"              - level: {level}",
                      f"                value: {number(value)}",
                      "                cost:",
                      f"                  money: {price}"]
        text = text[:initial_at] + "\n".join(lines) + "\n" + text[end:]
    path.text = text
    path.save()


def write_sleigh(root: Path):
    path = Text(root / "new-year/gift/giftDelivery.yml")
    for key, values in m.SLEIGH_UPGRADES.items():
        first = m.SLOT_FIRST_PRICE if key == "slotUpgrades" else m.UPGRADE_FIRST_PRICE
        name = "slots" if key == "slotUpgrades" else "value"
        lines = [f"        - {{{name}: {number(v)}, cost: {price}}}"
                 for v, price in zip(values, m.upgrade_prices(len(values), first))]
        start = path.text.index(f"      {key}:\n") + len(f"      {key}:\n")
        end = block_end(path.text, start, 7)
        path.text = path.text[:start] + "\n".join(lines) + "\n" + path.text[end:]
    path.save()


ELF_COST = re.compile(r"(elfPurchaseCosts: \[|slotPurchaseCosts: \[|, cost: )([\d, ]+)")


def elf_budget(row: dict) -> float:
    """Snowflakes of a rebirth left for the elves after the snowflake gate."""
    return row["snowflakes_per_minute"] * row["minutes"] * (1 - m.ASSUMPTIONS["snowflake_gate_share"])


# Relative prices of the elf purchases of a world in the order of elf.yml: per section the elves, the slots, then the
# levels of each upgrade. Only their order matters: prices climb geometrically along it.
ELF_UPGRADE = [500, 1500, 4500, 12000]
ELF_SHAPE = {
    "GIFTS": [60, 600] + [300] + ELF_UPGRADE * 3,
    "WOOD": [12, 90, 400] + [70, 320] + [100, 300, 900, 2500, 7000] + [150, 500, 1500, 4500, 12000]
            + [100, 400, 1200, 3500, 10000] * 2,
    "FLOWERS": [18, 90, 400] + [70, 320] + [100, 300, 900, 2500, 7000] + [150, 500, 1500, 4500, 12000]
               + [100, 400, 1200, 3500, 10000] * 2,
}


def write_elves(root: Path, economy: Economy):
    """Elves start over on rebirth. In each world the cheapest elf purchase costs a quarter minute of the snowflakes of
    the first rebirth there and the whole set the elf share of the last one, so every rebirth affords a few more."""
    path = Text(root / "new-year/elf.yml")
    text = path.text
    starts = [match.start() for match in re.finditer(r"^      - worldId: '(\d)'\n", text, re.M)] + [len(text)]
    shape = [value for section in ELF_SHAPE.values() for value in section]
    steps = sorted(set(shape))
    counts = [shape.count(value) for value in steps]
    parts = [text[:starts[0]]]
    for world, (start, end) in enumerate(zip(starts, starts[1:]), start=1):
        block = text[start:end]
        first = economy.rows[m.WORLD_UNLOCKS[world]]
        last = economy.rows[m.WORLD_UNLOCKS.get(world + 1, m.REBIRTHS + 1) - 2]
        low, total = 0.25 * first["snowflakes_per_minute"], 0.9 * elf_budget(last)
        ratio_low, ratio_high = 1.0, 2.0
        for _ in range(60):
            ratio = (ratio_low + ratio_high) / 2
            if sum(count * low * ratio ** i for i, count in enumerate(counts)) > total:
                ratio_high = ratio
            else:
                ratio_low = ratio
        price = {value: m.nice(low * ratio ** i) for i, value in enumerate(steps)}
        prices = iter(price[value] for value in shape)
        block = ELF_COST.sub(lambda match: match.group(1) + ", ".join(
            str(next(prices)) for _ in match.group(2).split(",")), block)
        if next(prices, None) is not None:
            raise ValueError(f"elf.yml: world {world} has fewer purchases than ELF_SHAPE")
        parts.append(block)
    path.text = "".join(parts)
    path.save()


# ---------------------------------------------------------------------------------------------------------- rewards

WHEEL_TITLE = "i18n.simulator.new_year.fortune_wheel.wheels.{wheel}.sections.{key}.title"


def wheel_sections() -> dict[str, list[tuple[str, int, list[str], str]]]:
    item = lambda name, count=1: game_object(name, count)
    return {
        "hourly": [
            ("profit-booster", 16, item("local-profit-booster"), "Бустер дохода"),
            ("production-booster", 14, item("local-production-booster"), "Бустер добычи"),
            ("harvest-booster", 12, item("local-harvest-speed-booster"), "Бустер сбора"),
            ("snowflake-booster", 12, item("local-snowflake-booster"), "Бустер снежинок"),
            ("profit-boosters", 6, item("local-profit-booster", 2), "Два бустера дохода"),
            ("snowflake-boosters", 5, item("local-snowflake-booster", 2), "Два бустера снежинок"),
            ("crystal", 15, item("rezonit"), "Резонит"),
            ("crystals", 10, item("rezonit", 2), "2 резонита"),
            ("crystals-large", 4, item("rezonit", 4), "4 резонита"),
            ("protection", 6, item("awakening-protection-catalyst"), "Катализатор защиты"),
        ],
        "daily": [
            ("profit-boosters", 14, item("local-profit-booster", 2), "Два бустера дохода"),
            ("production-boosters", 12, item("local-production-booster", 2), "Два бустера добычи"),
            ("harvest-boosters", 10, item("local-harvest-speed-booster", 2), "Два бустера сбора"),
            ("snowflake-boosters", 10, item("local-snowflake-booster", 2), "Два бустера снежинок"),
            ("profit-boosters-large", 4, item("local-profit-booster", 4), "Четыре бустера дохода"),
            ("crystals", 16, item("rezonit", 3), "3 резонита"),
            ("crystals-large", 8, item("rezonit", 6), "6 резонита"),
            ("crystals-jackpot", 2, item("rezonit", 15), "15 резонита"),
            ("protection", 10, item("awakening-protection-catalyst"), "Катализатор защиты"),
            ("aura-key", 2, item("aura-key"), "Ключ ауры"),
        ],
    }


def write_wheel(root: Path) -> dict:
    path = Text(root / "new-year/fortuneWheel.yml")
    titles = {}
    for wheel, sections in wheel_sections().items():
        wheel_at = path.text.index(f"      {wheel}:\n")
        start = path.text.index("        sections:\n", wheel_at) + len("        sections:\n")
        end = block_end(path.text, start, 6)
        lines = []
        for key, weight, rewards, title in sections:
            i18n_key = key.replace("-", "_")
            titles.setdefault(wheel, {})[i18n_key] = {"title": title}
            lines += [f"          - id: {key}",
                      f"            title: '{WHEEL_TITLE.format(wheel=wheel, key=i18n_key)}'",
                      f"            weight: {weight}",
                      "            rewards:"]
            lines += [" " * 14 + line for line in rewards]
            lines.append("")
        path.text = path.text[:start] + "\n".join(lines) + "\n" + path.text[end:].lstrip("\n")
    path.text = path.text.rstrip("\n") + "\n"
    path.save()
    return titles


def write_santa(root: Path):
    path = Text(root / "new-year/event/santaEvent.yml")
    path.text = re.sub(r"rewardPool: location-\d", "rewardPool: santa", path.text)
    entries = [
        ("profit-booster", 20, game_object("local-profit-booster", 1)),
        ("production-booster", 18, game_object("local-production-booster", 1)),
        ("harvest-booster", 14, game_object("local-harvest-speed-booster", 1)),
        ("snowflake-booster", 14, game_object("local-snowflake-booster", 1)),
        ("awakening-crystal", 20, game_object("rezonit", 1)),
        ("awakening-crystals", 8, game_object("rezonit", 2)),
        ("protection-catalyst", 2, game_object("awakening-protection-catalyst", 1)),
    ]
    lines = ["    rewardPools:", "      santa:", "        entries:"]
    for key, weight, rewards in entries:
        lines += [f"          - id: {key}", f"            weight: {weight}", "            rewards:"]
        lines += [" " * 14 + line for line in rewards]
        lines.append("")
    start = path.text.index("    rewardPools:\n")
    end = block_end(path.text, start + 20, 4)
    path.text = path.text[:start] + "\n".join(lines).rstrip("\n") + "\n" + path.text[end:]
    path.save()


QUEST_MONEY_MINUTES = {1: [0.5, 1, 2, 4], 2: [2, 5, 10, 20], 3: [2, 5, 10, 20]}
QUEST_SNOW_MINUTES = {1: [0.25, 0.75, 1.5, 3, 6], 2: [0.5, 1.5, 3, 6, 10], 3: [0.5, 1.5, 3, 6, 10]}


def write_quests(root: Path, economy: Economy):
    path = Text(root / "new-year/quest.yml")
    text = path.text
    for world in (1, 2, 3):
        entry = economy.at_entry(world)
        goals = {f"ny-l{world}-0{i + 1}": goal(entry["snowflakes_per_minute"] * minutes)
                 for i, minutes in enumerate(QUEST_SNOW_MINUTES[world])}
        goals |= {f"ny-l{world}-0{i + 6}": goal(entry["money_per_minute"] * minutes)
                  for i, minutes in enumerate(QUEST_MONEY_MINUTES[world])}
        rewards = {
            f"ny-l{world}-06": [game_object("local-production-booster", 1)],
            f"ny-l{world}-07": [game_object("local-snowflake-booster", 1)],
            f"ny-l{world}-08": [game_object("local-harvest-speed-booster", 1)],
            f"ny-l{world}-09": [game_object("local-profit-booster", 1)],
            f"ny-l{world}-13": [game_object("awakening-protection-catalyst", 1),
                                game_object("rezonit", {1: 2, 2: 3, 3: 4}[world])],
        }
        for quest_id in sorted(set(goals) | set(rewards)):
            match = re.search(r"^          - id: %s\n" % quest_id, text, re.M)
            end = block_end(text, match.end(), 10)
            block = text[match.start():end]
            if quest_id in goals:
                target = goals[quest_id]
                block = re.sub(r"(\n\s+resourceName: \w+\n\s+value: )\d+", lambda g: g.group(1) + str(target), block)
                block = re.sub(r"(description: '[^']*\|!\|)[^']*'", lambda g: g.group(1) + spaced(target) + "'", block)
            if quest_id in rewards:
                start = block.index("            rewards:\n") + len("            rewards:\n")
                stop = block_end(block, start, 12)
                lines = []
                for number_, reward in enumerate(rewards[quest_id], start=1):
                    reward = [reward[0], f"  id: {quest_id}-reward-{number_}"] + [l for l in reward[1:]]
                    lines += [" " * 14 + line for line in reward]
                block = block[:start] + "\n".join(lines) + "\n" + block[stop:]
            text = text[:match.start()] + block + text[end:]
    path.text = text
    path.save()


# ------------------------------------------------------------------------------------------------------- battle pass

BP_LEVELS = 40
BP_XP = 500
ICON = "${simulator.storage}/new-year/donate/"
BP_KINDS = {
    "local-snowflake-booster": ("${simulator.donate.displays.local-snowflake-booster.path}", "Бустер снежинок x%s",
                                "Личный бустер снежинок на 30 минут"),
    "local-harvest-speed-booster": ("${simulator.donate.displays.local-harvest-speed-booster.path}",
                                    "Бустер сбора x%s", "Личный бустер скорости сбора на 30 минут"),
    "rezonit": (ICON + "pets/awakening-crystal.png", "Резонит x%s", "Кристаллы для пробуждения питомцев"),
    "local-profit-booster": (ICON + "boosters/profit-booster.png", "Бустер дохода x%s",
                             "Личный бустер дохода на 30 минут"),
    "local-production-booster": (ICON + "boosters/production-booster.png", "Бустер добычи x%s",
                                 "Личный бустер добычи на 30 минут"),
    "awakening-protection-catalyst": (ICON + "pets/pet-protection-catalyst.png", "Катализатор защиты x%s",
                                      "Защищает питомца при пробуждении"),
    "aura-key": (ICON + "keys/aura-key.png", "Ключ ауры x%s", "Открывает сундук аур"),
    "donate-pet-key": (ICON + "keys/donate-pet-key.png", "Ключ питомца x%s", "Открывает донатный сундук питомцев"),
    "patron-summon-key": (ICON + "keys/patron-key.png", "Ключ призыва x%s", "Призывает покровителя"),
}


BP_CYCLE = ["local-snowflake-booster", "local-profit-booster", "local-harvest-speed-booster",
            "local-production-booster"]


def bp_reward(level: int, premium: bool) -> tuple[str, list[str], int]:
    """The reward kind, its YAML and the count shown in the title."""
    if premium:
        milestones = {10: ("aura-key", 1), 20: ("patron-summon-key", 1), 25: ("donate-pet-key", 1),
                      30: ("aura-key", 2), 40: ("patron-summon-key", 2)}
        if level in milestones:
            name, count = milestones[level]
            return name, game_object(name, count), count
        if level % 5:
            name = BP_CYCLE[level % 5 - 1]
            return name, game_object(name, 2), 2
        return "rezonit", game_object("rezonit", 3 + level // 10), 3 + level // 10
    if level in (10, 20, 30):
        return "awakening-protection-catalyst", game_object("awakening-protection-catalyst", 1), 1
    if level == 40:
        return "aura-key", game_object("aura-key", 1), 1
    if level % 5:
        name = BP_CYCLE[level % 5 - 1]
        return name, game_object(name, 1), 1
    return "rezonit", game_object("rezonit", 1 + level // 10), 1 + level // 10


def write_battle_pass(root: Path) -> dict:
    path = Text(root / "new-year/battlepass/levels.yml")
    start = path.text.index("    levels:\n")
    lines = ["    levels:"]
    for level in range(1, BP_LEVELS + 1):
        lines += [f"      - requiredXp: {BP_XP}"]
        for premium in (False, True):
            kind, reward, count = bp_reward(level, premium)
            texture, _, _ = BP_KINDS[kind]
            key = kind.replace("-", "_")
            title = f"i18n.simulator.new_year.battle_pass.rewards.{key}.title|!|{count}"
            prefix = "premium" if premium else "free"
            lines += [f"        {'premiumRewardType' if premium else 'rewardType'}: DIRECT",
                      f"        {'premiumRewards' if premium else 'rewards'}:",
                      "          - reward:"]
            reward = [reward[0], f"  id: ny-bp-{prefix}-{level}-{kind}"] + reward[1:]
            lines += [" " * 14 + line.lstrip("- ") if i == 0 else " " * 12 + line for i, line in enumerate(reward)]
            lines += ["            icon:",
                      "              type: textured",
                      f"              texture: {texture}",
                      "              scale: 1.0",
                      f"            quality: *ny-bp-{'premium' if premium else 'common'}",
                      "            tooltip:",
                      f"              title: '{title}'",
                      f"              description: 'i18n.simulator.new_year.battle_pass.rewards.{key}.description'"]
        lines.append("")
    path.text = path.text[:start] + "\n".join(lines).rstrip("\n") + "\n"
    path.save()
    return {kind.replace("-", "_"): {"title": title, "description": description}
            for kind, (_, title, description) in BP_KINDS.items()}


BP_QUESTS = {
    "hourlyQuests.yml": [
        ("play-time", "ny-bp-hourly-play", 20, 20), ("play-time", "ny-bp-hourly-play-long", 45, 20),
        ("open-loot-box", "ny-bp-hourly-boxes", 1, 20),
    ],
    "dailyQuests.yml": [
        ("play-time", "ny-bp-daily-play", 60, 100), ("play-time", "ny-bp-daily-play-long", 150, 100),
        ("reborn", "ny-bp-daily-reborn", 1, 100), ("open-loot-box", "ny-bp-daily-boxes", 5, 100),
    ],
    "seasonalQuests.yml": [
        ("reborn", "ny-bp-seasonal-reborn-30", 30, 500), ("reborn", "ny-bp-seasonal-reborn-75", 75, 500),
        ("reborn", "ny-bp-seasonal-reborn-150", 150, 500), ("play-time", "ny-bp-seasonal-play", 1200, 500),
        ("play-time", "ny-bp-seasonal-play-long", 3000, 500), ("open-loot-box", "ny-bp-seasonal-boxes", 100, 500),
    ],
}


def write_battle_pass_quests(root: Path):
    for name, quests in BP_QUESTS.items():
        path = Text(root / "new-year/battlepass" / name)
        start = path.text.index("        quests:\n") + len("        quests:\n")
        lines = []
        for kind, quest_id, amount, xp in quests:
            lines += [f"          - xpReward: {xp}", "            requirement:", f"              type: {kind}",
                      f"              id: {quest_id}"]
            if kind == "play-time":
                lines.append(f"              minutes: {amount}")
            elif kind == "reborn":
                lines.append(f"              times: {amount}")
            else:
                lines += ["              lootBoxIds:", "                - lb-pet1", "                - lb-pet2",
                          "                - lb-pet3", f"              count: {amount}"]
            lines.append("")
        path.text = path.text[:start] + "\n".join(lines).rstrip("\n") + "\n"
        path.save()


# ---------------------------------------------------------------------------------------------------------- texts

def write_texts(root: Path, wheel_titles: dict, bp_texts: dict):
    path = root / "i18n/new_year/config/ru_RU.json"
    raw = path.read_bytes().decode("utf-8")
    crlf = "\r\n" in raw
    data = json.loads(raw)
    new_year = data["simulator"]["new_year"]
    for wheel, sections in wheel_titles.items():
        new_year["fortune_wheel"]["wheels"][wheel]["sections"] = sections
    battle_pass = new_year["battle_pass"]
    battle_pass.pop("levels", None)
    battle_pass["rewards"] = bp_texts
    text = json.dumps(data, ensure_ascii=False, indent=2)
    text = re.sub("[-]", lambda c: "\\u%04X" % ord(c.group()), text) + "\n"
    if crlf:
        text = text.replace("\n", "\r\n")
    path.write_bytes(text.encode("utf-8"))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("model")
    parser.add_argument("--configs", default=str(Path(__file__).resolve().parents[3] / "configs"))
    args = parser.parse_args()
    root = Path(args.configs)
    economy = Economy(json.loads(Path(args.model).read_text(encoding="utf-8")))
    write_rebirth(root, economy)
    write_talent_tree(root)
    write_worlds(root)
    write_tools(root)
    write_sleigh(root)
    write_elves(root, economy)
    wheel_titles = write_wheel(root)
    write_santa(root)
    write_quests(root, economy)
    bp_texts = write_battle_pass(root)
    write_battle_pass_quests(root)
    write_texts(root, wheel_titles, bp_texts)
    print("first rebirth price", economy.rows[0]["cost"], "last", economy.rows[-1]["cost"])


if __name__ == "__main__":
    main()
