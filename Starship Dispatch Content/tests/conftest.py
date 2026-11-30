from pathlib import Path

import pytest

from pipeline.gdd import GDD, read_facts

ROOT = Path(__file__).resolve().parent.parent
GDD_PATH = ROOT / "gdd" / "starship-dispatch-gdd-v1.2.md"


@pytest.fixture(scope="session")
def gdd():
    return GDD(GDD_PATH)


@pytest.fixture(scope="session")
def facts(gdd):
    return read_facts(gdd)
