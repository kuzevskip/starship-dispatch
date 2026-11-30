from pathlib import Path

import pytest

from styleguide.gdd import GDD
from styleguide.guide import build

ROOT = Path(__file__).resolve().parent.parent


@pytest.fixture(scope="session")
def guide():
    return build(GDD(ROOT / "gdd" / "starship-dispatch-gdd-v1.5.md"))
