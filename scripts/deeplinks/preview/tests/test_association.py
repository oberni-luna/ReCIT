import json
import unittest
from pathlib import Path
from typing import Any

ASSOCIATION: Path = Path(__file__).resolve().parents[2] / "apple-app-site-association"


@unittest.skipUnless(ASSOCIATION.exists(), "only preview/ is mounted")
class AssociationTests(unittest.TestCase):
    def test_ties_the_domain_to_the_app_and_to_its_app_clip(self) -> None:
        association: dict[str, Any] = json.loads(ASSOCIATION.read_text())

        self.assertEqual(
            association["applinks"]["details"][0]["appIDs"],
            ["VH79XGK7M2.studio.lunabee.nouveau-recit"]
        )
        self.assertEqual(association["appclips"], {"apps": ["VH79XGK7M2.studio.lunabee.nouveau-recit.Clip"]})
