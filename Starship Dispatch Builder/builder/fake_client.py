"""An offline stand-in for the API, so the Builder runs and is tested with no key and no cost.

It doesn't try to implement the game. For whichever feature the Builder picks, it writes an
obviously fake placeholder (package `dryrun`) with the feature's types and a test class, so the
real scan → write → Gradle → verify → re-scan loop runs end to end. The script misbehaves on
purpose so a dry run goes through the recovery paths:
  - the first reply's test fails           -> verify rejects it, files are undone, retried with the error
  - the first reply asks one design question -> recorded in BUILDER_STATE.md
Token counts are estimated from text length (about 4 characters per token).
"""
import json
import re
from types import SimpleNamespace

BASE_PACKAGE = "com.pumpkincoding.starshipdispatch"


def _reply(data: dict, input_chars: int) -> SimpleNamespace:
    text = json.dumps(data)
    usage = SimpleNamespace(input_tokens=input_chars // 4, output_tokens=len(text) // 4,
                            cache_creation_input_tokens=0, cache_read_input_tokens=0)
    return SimpleNamespace(stop_reason="end_turn", content=[SimpleNamespace(type="text", text=text)],
                           stop_details=None, usage=usage)


class _Stream:
    def __init__(self, response):
        self.response = response

    def __enter__(self):
        return self

    def __exit__(self, *exc):
        return False

    def get_final_message(self):
        return self.response


class FakeClient:
    def __init__(self, fail_first: bool = True):
        self.calls: list[dict] = []
        self.fail_first = fail_first
        self.beta = SimpleNamespace(messages=SimpleNamespace(stream=self._stream))

    def _stream(self, **params):
        self.calls.append(params)
        context = params["system"][0]["text"]
        payload = json.loads(params["messages"][0]["content"])
        self.payload = payload
        feature = payload["feature"]
        failing = self.fail_first and len(self.calls) == 1
        data = {
            "files": self._files(feature, context, failing),
            "summary": f"Dry-run placeholder for {feature['id']} (not real game code).",
            "gdd_questions": [f"{feature['gdd_sections'][0]}: placeholder question from the dry run."]
            if failing else [],
        }
        chars = sum(len(b["text"]) for b in params["system"]) + len(params["messages"][0]["content"])
        return _Stream(_reply(data, chars))

    def _files(self, feature: dict, context: str, failing: bool) -> list[dict]:
        fid = feature["id"]
        # The first allowed folder, e.g. "core/domain/src/**/*.kt" -> core/domain, package ...core.domain.dryrun
        folder = self.payload["allowed_paths"][0].split("/src/")[0]
        package = f"{BASE_PACKAGE}.{folder.replace('/', '.')}.dryrun"
        package_dir = package.replace(".", "/")
        existing = set(re.findall(r"(?:class|object|interface)\s+([A-Z]\w*)", context))
        files = []
        for name in feature["code_types"]:
            if name in existing:
                continue   # extends an existing type; the placeholder leaves it alone
            files.append({
                "path": f"{folder}/src/commonMain/kotlin/{package_dir}/{name}.kt",
                "content": f"package {package}\n\n"
                           f"/** Dry-run placeholder for {fid}; not game code. */\n"
                           f"object {name} {{\n    const val FEATURE = \"{fid}\"\n}}\n",
            })
        test = feature["test_class"]
        if test:
            expected = '"not ' + fid + '"' if failing else '"' + fid + '"'
            checks = "\n".join(f"        assertEquals({expected}, {n}.FEATURE)"
                               for n in feature["code_types"] if n not in existing) or "        assertEquals(1, 1)"
            files.append({
                "path": f"{folder}/src/commonTest/kotlin/{package_dir}/{test}.kt",
                "content": f"package {package}\n\n"
                           f"import kotlin.test.Test\nimport kotlin.test.assertEquals\n\n"
                           f"class {test} {{\n    @Test\n    fun placeholder() {{\n{checks}\n    }}\n}}\n",
            })
        return files
