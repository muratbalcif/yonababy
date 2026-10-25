"""Regression fixtures for the SDK-independent localization gate."""
import contextlib
import importlib.util
import io
import json
from pathlib import Path
import tempfile
import unittest

spec = importlib.util.spec_from_file_location('localization_gate', Path(__file__).with_name('check-mobile-localization.py'))
gate = importlib.util.module_from_spec(spec)
spec.loader.exec_module(gate)


class LocalizationGateTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        self.previous_root = gate.ROOT
        self.addCleanup(setattr, gate, 'ROOT', self.previous_root)
        gate.ROOT = self.root
        self.write('apps/android/app/src/main/res/values/strings.xml', '<resources><string name="count">%1$d / %2$s</string></resources>')
        self.catalog = {'sourceLanguage': 'tr', 'strings': {'common.save': {'localizations': {'tr': {'stringUnit': {'state': 'translated', 'value': 'Kaydet'}}}}}}
        self.write_catalog()

    def write(self, name, content):
        path = self.root / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(content)

    def write_catalog(self):
        self.write('apps/ios/WatchShared/Localizable.xcstrings', json.dumps(self.catalog))

    def check(self):
        with contextlib.redirect_stdout(io.StringIO()):
            return gate.check()

    def test_translations_may_reorder_parameters_but_not_change_their_types(self):
        path = 'apps/android/app/src/main/res/values-en/strings.xml'
        self.write(path, '<resources><string name="count">%2$s: %1$d</string></resources>')
        self.assertEqual([], self.check())
        self.write(path, '<resources><string name="count">%2$s: %1$s</string></resources>')
        self.assertTrue(any('format arguments differ' in e for e in self.check()))

    def test_missing_native_and_dynamic_resource_keys_are_rejected(self):
        self.write('apps/android/app/src/main/java/Screen.kt', 'val label = R.string.missing\nval error = localized("absent")')
        errors = self.check()
        self.assertTrue(any('missing string missing' in e for e in errors))
        self.assertTrue(any('missing string absent' in e for e in errors))

    def test_active_ui_copy_is_rejected_but_comments_and_counts_are_allowed(self):
        path = 'apps/android/app/src/main/java/Screen.kt'
        self.write(path, '/* Text("Eski başlık") */\n// Text("Örnek")\nText("$count")')
        self.assertEqual([], self.check())
        self.write(path, 'Text("Kaydet")')
        self.assertTrue(any('hardcoded UI text: Kaydet' in e for e in self.check()))
        self.write('apps/ios/Yonababy/Screen.swift', 'Text("Başlık")')
        self.assertTrue(any('hardcoded UI text: Başlık' in e for e in self.check()))

    def test_catalog_requires_a_turkish_fallback(self):
        del self.catalog['strings']['common.save']['localizations']['tr']
        self.write_catalog()
        self.assertTrue(any('missing source value' in e for e in self.check()))


if __name__ == '__main__':
    unittest.main()
