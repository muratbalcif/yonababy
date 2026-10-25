#!/usr/bin/env python3
"""Validate native string resources and format arguments without SDK dependencies."""
from __future__ import annotations

import json
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
FORMAT = re.compile(r"%(?:(\d+)\$)?[-+ #0,(]*\d*(?:\.\d+)?(?:hh|ll|[hljztL])?([@a-zA-Z%])")


def parameters(value: str) -> dict[int, str]:
    result: dict[int, str] = {}
    ordinal = 0
    for match in FORMAT.finditer(value):
        kind = match[2]
        if kind in ('%', 'n'):
            continue
        ordinal += 1
        index = int(match[1]) if match[1] else ordinal
        previous = result.setdefault(index, kind)
        if previous != kind:
            raise ValueError(f'Conflicting formats for argument {index}: {previous}/{kind}')
    return result


def read_android(path: Path) -> dict[str, str]:
    strings: dict[str, str] = {}
    for element in ET.parse(path).getroot():
        if element.tag != 'string':
            continue
        key = element.attrib['name']
        if key in strings:
            raise ValueError(f'{path.relative_to(ROOT)}: duplicate key {key}')
        strings[key] = ''.join(element.itertext())
    return strings


UI_LITERAL = {
    'swift': re.compile(r'\b(?:Text|Button|Label|TextField|SecureField|Toggle|Picker|Section|ProgressView|navigationTitle|accessibilityLabel|accessibilityHint|alert|confirmationDialog)\(\s*"((?:[^"\\]|\\.)*)"'),
    'kt': re.compile(r'\b(?:Text|contentDescription)\s*(?:\(\s*(?:text\s*=\s*)?|=\s*)"((?:[^"\\]|\\.)*)"'),
}


def check_ui_literals() -> list[str]:
    """Guard direct native UI copy; technical identifiers and numeric labels are excluded."""
    errors = []
    for area, extension in [('apps/ios', 'swift'), ('apps/android', 'kt')]:
        for path in (ROOT / area).rglob('*.' + extension):
            if any(part in path.parts for part in ('DerivedData', 'build', 'tools', 'YonababyTests', 'YonababyUITests')):
                continue
            if extension == 'kt' and '/src/main/' not in str(path):
                continue
            source = path.read_text()
            # Mask block comments while keeping diagnostic line numbers stable.
            source = re.sub(r'/\*.*?\*/', lambda m: re.sub(r'[^\n]', ' ', m[0]), source, flags=re.S)
            for match in UI_LITERAL[extension].finditer(source):
                value = match[1]
                # A count/identifier shown on its own is data, not translatable copy.
                value = re.sub(r'\$\{.*?\}|\$[A-Za-z_]\w*|\\\(.*?\)', '', value)
                if not re.search(r'[A-Za-zÇĞİÖŞÜçğıöşü]', value):
                    continue
                line = source.count('\n', 0, match.start()) + 1
                if source.splitlines()[line - 1].lstrip().startswith('//'):
                    continue
                errors.append(f'{path.relative_to(ROOT)}:{line}: hardcoded UI text: {match[1]}')
    return errors


def check() -> list[str]:
    errors: list[str] = check_ui_literals()
    folders = list((ROOT / 'apps/android').glob('**/src/main/res/values'))
    all_keys: set[str] = set()
    android_count = 0
    for folder in folders:
        source: dict[str, str] = {}
        for path in folder.glob('*.xml'):
            for key, value in read_android(path).items():
                if key in source:
                    errors.append(f'{path.relative_to(ROOT)}: duplicate default key {key}')
                source[key] = value
        all_keys.update(source)
        android_count += len(source)
        for translated in folder.parent.glob('values-*/*.xml'):
            for key, value in read_android(translated).items():
                if key not in source:
                    errors.append(f'{translated.relative_to(ROOT)}: no default value for {key}')
                elif parameters(source[key]) != parameters(value):
                    errors.append(f'{translated.relative_to(ROOT)}: format arguments differ for {key}')
    for path in (ROOT / 'apps/android').glob('**/src/main/**/*.kt'):
        content = path.read_text()
        refs = re.findall(r'\bR\.string\.(\w+)', content)
        refs += re.findall(r'\blocalized\(\s*"([a-z][a-z0-9_]*)"', content)
        for key in refs:
            if key not in all_keys:
                errors.append(f'{path.relative_to(ROOT)}: missing string {key}')
    ios_count = 0
    for path in (ROOT / 'apps/ios').rglob('*.xcstrings'):
        if 'DerivedData' in path.parts:
            continue
        catalog = json.loads(path.read_text())
        language = catalog['sourceLanguage']
        if language != 'tr':
            errors.append(f'{path.relative_to(ROOT)}: expected Turkish source language')
        for key, entry in catalog['strings'].items():
            units = entry.get('localizations', {})
            original = units.get(language, {}).get('stringUnit', {}).get('value')
            if original is None:
                errors.append(f'{path.relative_to(ROOT)}: missing source value for {key}')
                continue
            ios_count += 1
            for locale, localized in units.items():
                value = localized.get('stringUnit', {}).get('value')
                if value is not None and parameters(original) != parameters(value):
                    errors.append(f'{path.relative_to(ROOT)}: {locale} format arguments differ for {key}')
    helper = ROOT / 'apps/ios/WatchShared/L10n.swift'
    shared = ROOT / 'apps/ios/WatchShared/Localizable.xcstrings'
    if helper.exists() and shared.exists():
        keys = json.loads(shared.read_text())['strings']
        for key in re.findall(r'\btext\("([^"]+)"', helper.read_text()):
            if key not in keys:
                errors.append(f'L10n.swift: missing catalog key {key}')
    if not ios_count:
        errors.append('iOS: no localized catalog entries found')
    print(f'Checked {android_count} Android default strings and {ios_count} iOS catalog entries.')
    return errors


if __name__ == '__main__':
    try:
        problems = check()
    except (ValueError, ET.ParseError, KeyError) as error:
        problems = [str(error)]
    for problem in problems:
        print(problem, file=sys.stderr)
    raise SystemExit(bool(problems))
