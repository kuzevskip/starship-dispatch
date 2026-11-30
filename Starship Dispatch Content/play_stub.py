#!/usr/bin/env python3
"""A terminal stub of the game's Dispatch, Mission Report and Sector Event screens.

It loads the three content files through the game's content loader (game/loader.py), exactly as
the app will, then plays one mission and one sector event using the GDD's rules in simplified
form: fallback votes (A.5), the safety check (A.1), injury and death (A.3), and Okafor's
backstory memory (2.2, 2.6). Its job is to prove the generated text works in the game's dialogue
path. It is not the game: there is no ship time, storm, relationships or upgrades.

  python play_stub.py                      a random mission and event (prints the seed to repeat it)
  python play_stub.py --tutorial           the tutorial's second mission: Okafor leads Lin at a cave-in
  python play_stub.py --event E1 --choice A
  python play_stub.py --content output/dry-run
"""
import argparse
import random
import sys
from pathlib import Path

from game import rules_data as R
from game.loader import ContentError, fill, load_content

ROOT = Path(__file__).resolve().parent
ORDERS = ["Bring it home", "Nobody gets hurt", "Your call"]
LABEL = {"push_deeper": "Push deeper", "proceed": "Proceed", "abort": "Abort"}
CREW = {m["id"]: m for m in R.CREW}
HAZARDS = {h["id"]: h for h in R.HAZARDS}


def fallback_vote(member: dict, stars: int, order: str, hazard: dict) -> str:
    """A.5: the trait's usual choice when the AI layer is off."""
    trait = member["trait"]
    if trait == "Reckless":
        return "push_deeper"
    if trait == "Cautious":
        return "abort" if stars >= 3 else "proceed"
    if trait == "Greedy":
        return "push_deeper" if stars >= 3 or hazard["category"] == "Opportunity" else "proceed"
    if order == "Bring it home":
        return "push_deeper"
    if order == "Nobody gets hurt":
        return "abort" if stars >= 3 else "proceed"
    return "proceed"


def backstory_applies(member: dict, hazard: dict, crew: list[dict], sector: int) -> bool:
    """2.6, A.7: Okafor's memory applies at Structural hazards with a crewmate aboard, through Sector 2."""
    b = R.BACKSTORY
    return (member["id"] == b["speakerId"] and hazard["category"] == b["category"]
            and len(crew) > 1 and sector <= b["strongThroughSector"])


def safety(crew: list[dict], leader: dict, stars: int, hazard: dict, action: str) -> int:
    """A.1"""
    s = R.SAFETY
    value = s["base"] + s["per_rank"] * leader["rank"]
    if any(R.CLASS_COUNTERS.get(m["class"]) == hazard["category"] for m in crew):
        value += s["counter"]
    value -= s["per_star"] * (stars + (0 if any(m["class"] == "Pilot" for m in crew) else 1))
    if action == "push_deeper":
        value -= s["push"]
    if len(crew) == 1:
        value -= s["solo"]
    return max(s["min"], min(s["max"], value))


def say(content, line_id: str, **names) -> str:
    line = content.lines[line_id]
    flag = "  (default line)" if line["provenance"] == "default-template" else ""
    return f"\"{fill(line['text'], **names)}\"  [{line_id}]{flag}"


def narrate(entry: dict, **names) -> str:
    flag = "  (default line)" if entry["provenance"] == "default-template" else ""
    return fill(entry["text"], **names) + flag


def dispatch_screen(content, rng, crew, leader, order, stars, resource, others):
    print("=" * 64 + "\nDISPATCH")
    print(f"Planet: {stars}★ {resource} · {R.PLANETS[stars][3]} hazard(s) · planned {R.PLANETS[stars][0]} min")
    print("Crew:   " + " · ".join(f"{m['name']} ({m['class']}, {m['trait']}, Rank {m['rank']})" for m in crew))
    print(f"Leader: {leader['name']} · Order: \"{order}\"")
    if others:
        a, b = rng.choice(crew), rng.choice(others)
        print(f"\nThe Captain tries to add {b['name']}, but {a['name']} and {b['name']} are in Distrust:")
        print(f"  {a['name']}: {say(content, a['id'] + '.refusal', crewmate=b['name'])}")


def mission(content, rng, crew, leader, order, stars, resource, hazard_ids, sector=1):
    print("\n" + "=" * 64 + "\nMISSION REPORT")
    planned, reward, _, count = R.PLANETS[stars]
    share = reward // count if resource == "fuel" else R.PLANETS[stars][2] // count
    cargo, minutes = 0, 0.0
    for n, hid in enumerate(hazard_ids, 1):
        hazard = HAZARDS[hid]
        h = content.hazards[hid]
        print(f"\nHazard {n}: {hazard['name']} ({hazard['category']})")
        print(f"  {narrate(h['setup'])}")
        votes = {}
        for m in crew:
            if backstory_applies(m, hazard, crew, sector):
                votes[m["id"]] = "abort"
                print(f"  {m['name']} votes Abort: {say(content, m['id'] + '.backstory')}")
                print(f"    → {R.ACTED_AGAINST_TYPE.format(name=R.BACKSTORY['crewmate'])}")
            else:
                action = fallback_vote(m, stars, order, hazard)
                votes[m["id"]] = action
                line_id = f"{m['id']}.action.{action}"
                print(f"  {m['name']} votes {LABEL[action]}: {say(content, line_id)}")
        decision = votes[leader["id"]]
        print(f"  Decision ({leader['name']} leads): {LABEL[decision]}")
        part = planned / count
        if decision == "abort":
            minutes += part * 0.5
            print(f"  {narrate(h['aborted'])}")
            break
        minutes += part * (1.25 if decision == "push_deeper" else 1)
        if hazard["category"] == "Opportunity" and decision == "proceed":
            passed, chance = True, 100
        else:
            chance = safety(crew, leader, stars, hazard, decision)
            passed = rng.random() * 100 < chance
        print(f"  Safety {chance}%: {'passed' if passed else 'failed'}")
        if passed:
            gain = share * (2 if hazard["category"] == "Opportunity" and decision == "push_deeper"
                            else 1.5 if decision == "push_deeper" else 1)
            cargo += int(gain)
            print(f"  {narrate(h['passed'])}")
            continue
        hurt = rng.choice(crew)
        print(f"  {narrate(h['failed'], crewmate=hurt['name'])}")
        if stars >= R.DEATH_CHANCE["min_stars"]:
            medic = any(m["class"] == "Medic" for m in crew if m is not hurt)
            if rng.random() < R.DEATH_CHANCE["with_medic" if medic else "default"]:
                print(f"  {R.DEATH_LINE.format(name=hurt['name'], hazard=hazard['name'].lower())}")
        break
    print(f"\nCargo: {cargo} {resource} · Time away: {minutes:.0f} min")


def event_screen(content, rng, event_id=None, choice_key=None, crew=None):
    event = content.events[event_id or rng.choice(sorted(content.events))]
    rule = next(e for e in R.EVENTS if e["id"] == event["id"])
    pair = rng.sample(crew, 2) if rule.get("pairEvent") else []
    names = {"crewmateA": pair[0]["name"], "crewmateB": pair[1]["name"]} if pair else {}
    print("\n" + "=" * 64 + f"\nSECTOR EVENT · {event['title']}")
    print(narrate(event["intro"], **names))
    for c in event["choices"]:
        print(f"  {c['key']}) {c['label']}  —  {c['effectText']}")
    choice = next((c for c in event["choices"] if c["key"] == choice_key), None) or rng.choice(event["choices"])
    print(f"\nThe Captain chooses {choice['key']}) {choice['label']}.")
    hurt = rng.choice(crew)["name"] if "{crewmate}" in choice["result"]["text"] else None
    print(narrate(choice["result"], **names, **({"crewmate": hurt} if hurt else {})))


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--content", type=Path, default=ROOT / "output", help="folder with the three content files")
    parser.add_argument("--seed", type=int, default=None, help="repeat a run")
    parser.add_argument("--tutorial", action="store_true", help="the tutorial's second mission (2.2)")
    parser.add_argument("--event", choices=[e["id"] for e in R.EVENTS], help="which sector event to show")
    parser.add_argument("--choice", choices=["A", "B", "C"], help="which choice to make in the event")
    args = parser.parse_args()

    try:
        content = load_content(args.content)
    except ContentError as e:
        print(f"The content loader rejected {args.content}:", file=sys.stderr)
        for p in e.problems[:20]:
            print(f"  - {p}", file=sys.stderr)
        return 1
    seed = args.seed if args.seed is not None else random.randrange(10_000)
    rng = random.Random(seed)
    print(f"Content: {args.content} (GDD v{content.docs['crew']['gddVersion']}) · seed {seed}")

    starting = [m for m in R.CREW if m["joins"] == "start"]
    if args.tutorial:
        crew = [CREW["okafor"], CREW["lin"]]
        leader, order, stars, resource, hazards = CREW["okafor"], "Your call", 1, "ore", ["cave_in"]
    else:
        crew = rng.sample(starting, rng.choice([2, 3]))
        leader = max(crew, key=lambda m: m["rank"])  # 2.3: highest rank by default
        order, stars, resource = rng.choice(ORDERS), rng.randint(1, 5), rng.choice(["fuel", "ore"])
        hazards = rng.sample(sorted(HAZARDS), R.PLANETS[stars][3])
    others = [m for m in starting if m not in crew]
    dispatch_screen(content, rng, crew, leader, order, stars, resource, others)
    mission(content, rng, crew, leader, order, stars, resource, hazards)
    event_screen(content, rng, args.event, args.choice, starting)
    return 0


if __name__ == "__main__":
    sys.exit(main())
