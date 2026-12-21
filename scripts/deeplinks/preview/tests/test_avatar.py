import os
import tempfile
import unittest
from pathlib import Path

from PIL import Image

from app.avatar import AVATAR_SIZE, Avatars, AvatarUnavailable
from tests.test_cover import RED, StubInventaire, png

PICTURE: str = "7a1c9e0b2d4f6a8c0e2b4d6f8a0c2e4b6d8f0a1c"


class AvatarsTests(unittest.TestCase):
    def setUp(self) -> None:
        self.directory: tempfile.TemporaryDirectory[str] = tempfile.TemporaryDirectory()
        self.addCleanup(self.directory.cleanup)

    def avatars(self, inventaire: StubInventaire, max_avatars: int = 10) -> Avatars:
        return Avatars(Path(self.directory.name), inventaire, max_avatars)

    def test_downloads_a_reader_s_picture_once_square_under_its_hash(self) -> None:
        inventaire: StubInventaire = StubInventaire(png((300, 200), RED))
        avatars: Avatars = self.avatars(inventaire)

        key: str | None = avatars.fetch(f"/img/users/{PICTURE}")
        again: str | None = avatars.fetch(f"/img/users/{PICTURE}")

        self.assertEqual((key, again), (PICTURE, PICTURE))
        self.assertEqual(inventaire.downloads, [f"https://inventaire.io/img/users/192x192/{PICTURE}"])
        path: Path | None = avatars.file(PICTURE)
        self.assertIsNotNone(path)
        with Image.open(path) as image:
            self.assertEqual((image.format, image.size), ("JPEG", AVATAR_SIZE))

    def test_gives_up_for_good_on_a_picture_that_is_not_inventaire_s_without_downloading_it(self) -> None:
        inventaire: StubInventaire = StubInventaire(png((10, 10), RED))

        for url in ("https://example.org/me.jpg", f"/img/entities/{PICTURE}", "/img/users/nope"):
            with self.subTest(url=url):
                with self.assertLogs("app.avatar", "WARNING"):
                    self.assertIsNone(self.avatars(inventaire).fetch(url))
        self.assertEqual(inventaire.downloads, [])

    def test_gives_up_for_good_on_a_picture_that_redirects_outside_the_allowed_hosts(self) -> None:
        with self.assertLogs("app.avatar", "WARNING"):
            key: str | None = self.avatars(StubInventaire(None, redirects_away=True)).fetch(f"/img/users/{PICTURE}")

        self.assertIsNone(key)

    def test_says_when_a_picture_cannot_be_had_now(self) -> None:
        for body in (None, b"not an image"):
            with self.subTest(body=body):
                with self.assertRaises(AvatarUnavailable):
                    self.avatars(StubInventaire(body)).fetch(f"/img/users/{PICTURE}")

    def test_serves_only_keys_it_downloaded(self) -> None:
        avatars: Avatars = self.avatars(StubInventaire(png((10, 10), RED)))

        self.assertIsNone(avatars.file(PICTURE))
        self.assertIsNone(avatars.file("../cover"))

    def test_keeps_at_most_max_avatars_deleting_the_least_recently_used(self) -> None:
        avatars: Avatars = self.avatars(StubInventaire(png((10, 10), RED)), max_avatars=2)
        oldest: str = "a" * 40
        middle: str = "b" * 40
        newest: str = "c" * 40

        avatars.fetch(f"/img/users/{oldest}")
        avatars.fetch(f"/img/users/{middle}")
        os.utime(Path(self.directory.name) / f"{oldest}.jpg", (0, 0))
        avatars.fetch(f"/img/users/{newest}")

        self.assertIsNone(avatars.file(oldest))
        self.assertIsNotNone(avatars.file(middle))
        self.assertIsNotNone(avatars.file(newest))
