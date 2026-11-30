"""The data contracts: which lines the game needs, and what each agent must return."""

CREWMATE = "{crewmate}"


def build_slots(game: dict) -> list[dict]:
    """Work out every line the game needs. Code decides this, so coverage can be verified."""
    slots = []
    for member in game["crew"]:
        trait = game["traits"][member["trait"]]
        base = {"speaker_id": member["id"], "speaker_name": member["name"], "trait": member["trait"]}
        for action in trait["allowed_actions"]:
            slots.append({
                **base,
                "slot_id": f"{member['id']}.action.{action}",
                "kind": "action",
                "action": action,
                "memory_type": None,
                "situation": f"At a hazard, this crew member votes to {action.replace('_', ' ')}: {game['actions'][action]}",
                "requires_crewmate_placeholder": False,
            })
        for memory_type, memory in game["strong_memories"].items():
            slots.append({
                **base,
                "slot_id": f"{member['id']}.memory.{memory_type}",
                "kind": "memory",
                "action": memory["action"],
                "memory_type": memory_type,
                "situation": memory["situation"],
                "requires_crewmate_placeholder": True,
            })
        slots.append({
            **base,
            "slot_id": f"{member['id']}.refusal",
            "kind": "refusal",
            "action": None,
            "memory_type": None,
            "situation": game["refusal_situation"],
            "requires_crewmate_placeholder": True,
        })
    return slots


_OPEN_QUESTIONS = {
    "type": "array",
    "items": {
        "type": "object",
        "properties": {"question": {"type": "string"}, "why_it_matters": {"type": "string"}},
        "required": ["question", "why_it_matters"],
        "additionalProperties": False,
    },
}


def voice_schema(game: dict) -> dict:
    return {
        "type": "object",
        "properties": {
            "voice_sheets": {
                "type": "array",
                "items": {
                    "type": "object",
                    "properties": {
                        "speaker_id": {"type": "string", "enum": [m["id"] for m in game["crew"]]},
                        "default_tone": {"type": "string", "enum": game["allowed_tones"]},
                        "speech_style": {"type": "string"},
                        "never_says": {"type": "array", "items": {"type": "string"}},
                    },
                    "required": ["speaker_id", "default_tone", "speech_style", "never_says"],
                    "additionalProperties": False,
                },
            },
            "open_questions": _OPEN_QUESTIONS,
        },
        "required": ["voice_sheets", "open_questions"],
        "additionalProperties": False,
    }


def lines_schema(game: dict) -> dict:
    return {
        "type": "object",
        "properties": {
            "lines": {
                "type": "array",
                "items": {
                    "type": "object",
                    "properties": {
                        "slot_id": {"type": "string"},
                        "tone": {"type": "string", "enum": game["allowed_tones"]},
                        "line": {"type": "string"},
                    },
                    "required": ["slot_id", "tone", "line"],
                    "additionalProperties": False,
                },
            },
            "open_questions": _OPEN_QUESTIONS,
        },
        "required": ["lines", "open_questions"],
        "additionalProperties": False,
    }


REVIEW_CHECKS = ["none", "invented_fact", "matches_situation", "names_memory",
                 "in_character", "tone_mismatch", "not_distinct"]


def review_schema() -> dict:
    return {
        "type": "object",
        "properties": {
            "reviews": {
                "type": "array",
                "items": {
                    "type": "object",
                    "properties": {
                        "slot_id": {"type": "string"},
                        "verdict": {"type": "string", "enum": ["pass", "fail"]},
                        "failed_check": {"type": "string", "enum": REVIEW_CHECKS},
                        "reason": {"type": "string"},
                    },
                    "required": ["slot_id", "verdict", "failed_check", "reason"],
                    "additionalProperties": False,
                },
            },
            "open_questions": _OPEN_QUESTIONS,
        },
        "required": ["reviews", "open_questions"],
        "additionalProperties": False,
    }


def final_schema(game: dict) -> dict:
    """The format of crew-quotes.json, the file the game loads."""
    return {
        "type": "object",
        "properties": {
            "game": {"const": game["game"]},
            "schema_version": {"const": 1},
            "generated_at": {"type": "string"},
            "model": {"type": "string"},
            "placeholder": {"const": CREWMATE},
            "lines": {
                "type": "array",
                "minItems": 1,
                "items": {
                    "type": "object",
                    "properties": {
                        "slot_id": {"type": "string"},
                        "speaker_id": {"enum": [m["id"] for m in game["crew"]]},
                        "kind": {"enum": ["action", "memory", "refusal", "backstory"]},
                        "action": {"type": ["string", "null"]},
                        "memory_type": {"type": ["string", "null"]},
                        "tone": {"enum": game["allowed_tones"]},
                        "line": {"type": "string", "minLength": 1},
                        "provenance": {"enum": ["ai-generated", "gdd-fixed", "default-template"]},
                        "status": {"enum": ["approved", "unreviewed", "default_needs_review", "fixed"]},
                    },
                    "required": ["slot_id", "speaker_id", "kind", "action", "memory_type",
                                 "tone", "line", "provenance", "status"],
                    "additionalProperties": False,
                },
            },
        },
        "required": ["game", "schema_version", "generated_at", "model", "placeholder", "lines"],
        "additionalProperties": False,
    }
