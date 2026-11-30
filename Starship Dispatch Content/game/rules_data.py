"""The game's own rules data, as the Kotlin rules module will define it.

The game never reads the GDD. Its content loader checks content files against these values,
the way the app will check them against its rules module. tests/test_game.py fails if this
file and the GDD ever disagree. GDD sections are given for each value.
"""

# 2.6 Crew, plus pronouns from 2.14 C1
CREW = [
    {"id": "reyes", "name": "Reyes", "class": "Pilot", "trait": "Loyal", "rank": 2, "joins": "start", "pronouns": "she/her"},
    {"id": "okafor", "name": "Okafor", "class": "Soldier", "trait": "Reckless", "rank": 3, "joins": "start", "pronouns": "he/him"},
    {"id": "lin", "name": "Lin", "class": "Medic", "trait": "Cautious", "rank": 1, "joins": "start", "pronouns": "she/her"},
    {"id": "vasquez", "name": "Vasquez", "class": "Engineer", "trait": "Greedy", "rank": 2, "joins": "start", "pronouns": "he/him"},
    {"id": "kade", "name": "Kade", "class": "Pilot", "trait": "Reckless", "rank": 1, "joins": "sector event", "pronouns": "they/them"},
    {"id": "mira", "name": "Mira", "class": "Medic", "trait": "Loyal", "rank": 2, "joins": "sector event", "pronouns": "she/her"},
]

# A.5 Allowed actions (Loyal: all three, depending on the order)
TRAIT_ACTIONS = {
    "Reckless": ["push_deeper", "proceed"],
    "Cautious": ["proceed", "abort"],
    "Greedy": ["push_deeper", "proceed"],
    "Loyal": ["push_deeper", "proceed", "abort"],
}

# A.7 Strong memory types, and which ones each trait can ever form (A.2, A.7): forming the first
# needs a trait that can vote Push deeper; the second needs a disobedient action that can injure,
# which only a push under "Nobody gets hurt" is.
STRONG_MEMORIES = ["CREWMATE_DIED_AFTER_MY_DECISION", "MY_DISOBEDIENCE_HURT_CREWMATE"]
TRAIT_MEMORIES = {
    "Reckless": ["CREWMATE_DIED_AFTER_MY_DECISION", "MY_DISOBEDIENCE_HURT_CREWMATE"],
    "Cautious": [],
    "Greedy": ["CREWMATE_DIED_AFTER_MY_DECISION", "MY_DISOBEDIENCE_HURT_CREWMATE"],
    "Loyal": ["CREWMATE_DIED_AFTER_MY_DECISION"],
}

# 2.2, 2.6 Okafor's backstory memory
BACKSTORY = {"speakerId": "okafor", "memoryType": "CREWMATE_DIED_AFTER_MY_DECISION", "crewmate": "Tomas",
             "category": "Structural", "strongThroughSector": 2}

# 2.6 Classes, 2.7 Hazards
CLASS_COUNTERS = {"Pilot": "Environmental", "Soldier": "Fauna", "Engineer": "Structural"}
HAZARDS = [
    {"id": "cave_in", "name": "Cave-in", "category": "Structural", "counteredBy": "Engineer"},
    {"id": "collapsing_shaft", "name": "Collapsing shaft", "category": "Structural", "counteredBy": "Engineer"},
    {"id": "drill_failure", "name": "Drill failure", "category": "Structural", "counteredBy": "Engineer"},
    {"id": "burrowing_predators", "name": "Burrowing predators", "category": "Fauna", "counteredBy": "Soldier"},
    {"id": "swarm_nest", "name": "Swarm nest", "category": "Fauna", "counteredBy": "Soldier"},
    {"id": "territorial_beast", "name": "Territorial beast", "category": "Fauna", "counteredBy": "Soldier"},
    {"id": "radiation_spike", "name": "Radiation spike", "category": "Environmental", "counteredBy": "Pilot"},
    {"id": "acid_storm", "name": "Acid storm", "category": "Environmental", "counteredBy": "Pilot"},
    {"id": "fuel_vent_eruption", "name": "Fuel vent eruption", "category": "Environmental", "counteredBy": "Pilot"},
    {"id": "rich_deep_vein", "name": "Rich deep vein", "category": "Opportunity", "counteredBy": "No one"},
    {"id": "derelict_cargo_pod", "name": "Derelict cargo pod", "category": "Opportunity", "counteredBy": "No one"},
    {"id": "storm_tracking_beacon", "name": "Storm-tracking beacon", "category": "Opportunity", "counteredBy": "No one"},
]

# A.10 Sector events. stormDelayHours: positive = the storm arrives later, negative = sooner.
EVENTS = [
    {"id": "E1", "title": "Distress beacon: stranded miners", "choices": [
        {"key": "A", "label": "Rescue them", "effects": {"recruit": "kade", "stormDelayHours": -2}},
        {"key": "B", "label": "Salvage their wrecked rig", "effects": {"ore": 80, "stormDelayHours": -1}},
        {"key": "C", "label": "Ignore", "effects": {}}]},
    {"id": "E2", "title": "Medical frigate wreck", "choices": [
        {"key": "A", "label": "Search the wreck", "effects": {"recruit": "mira", "stormDelayHours": -2}},
        {"key": "B", "label": "Take its supplies", "effects": {"healAllInjured": True}},
        {"key": "C", "label": "Ignore", "effects": {}}]},
    {"id": "E3", "title": "Ion current", "choices": [
        {"key": "A", "label": "Ride the current", "effects": {"stormDelayHours": 2, "fuel": -40}},
        {"key": "B", "label": "Stay on course", "effects": {}}]},
    {"id": "E4", "title": "Derelict refinery", "choices": [
        {"key": "A", "label": "Restart it", "effects": {"fuel": 60, "injureRandomCrewmate": True}},
        {"key": "B", "label": "Strip it", "effects": {"ore": 60}},
        {"key": "C", "label": "Ignore", "effects": {}}]},
    {"id": "E5", "title": "Passing freighter", "choices": [
        {"key": "A", "label": "Trade 60 ore for 40 fuel", "effects": {"ore": -60, "fuel": 40}},
        {"key": "B", "label": "Trade 40 fuel for 80 ore", "effects": {"fuel": -40, "ore": 80}},
        {"key": "C", "label": "Decline", "effects": {}}]},
    {"id": "E6", "title": "Old grudge", "pairEvent": True, "choices": [
        {"key": "A", "label": "Hold a hearing", "effects": {"pairScoreChange": 1, "stormDelayHours": -1}},
        {"key": "B", "label": "Let it go", "effects": {}}]},
]

# 2.14 G3 Character limits (after names are filled in)
LIMITS = {"crew_quote": 80, "hazard_text": 160, "event_intro": 240, "event_result": 160, "choice_label": 60}

# 2.5 Planets: danger -> (planned minutes, fuel, ore, hazards)
PLANETS = {1: (10, 20, 30, 1), 2: (20, 40, 60, 1), 3: (40, 90, 135, 2), 4: (60, 150, 225, 2), 5: (90, 240, 360, 2)}

# A.1 Safety check and A.3 death chance
SAFETY = {"base": 70, "counter": 20, "per_rank": 5, "bonded": 5, "per_star": 8, "push": 10, "solo": 10,
          "min": 10, "max": 95}
DEATH_CHANCE = {"default": 0.25, "with_medic": 0.125, "min_stars": 4}

# 2.2 The report's line when someone dies, and 2.3's tag for a memory-driven vote
DEATH_LINE = "{name} was killed at the {hazard}."
ACTED_AGAINST_TYPE = "Acted against type — remembers {name}"
