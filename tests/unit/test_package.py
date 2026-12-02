import unittest

from ramayana_ai import __version__


def test_package_has_version() -> None:
    assert __version__ == "0.1.0"


class TestPackage(unittest.TestCase):
    def test_version(self) -> None:
        self.assertEqual(__version__, "0.1.0")
