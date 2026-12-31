"""Check host Italian resource coverage, plural quantities and format arguments."""
from pathlib import Path
import re
import xml.etree.ElementTree as ET

root = Path(__file__).resolve().parent.parent
checked = 0
for module in ("app", "carlink-core"):
    resources = root / module / "src/main/res"
    for source in sorted((resources / "values").glob("*.xml")):
        all_originals = {n.attrib["name"]: n for n in ET.parse(source).getroot() if n.tag in ("string", "plurals")}
        originals = {k: n for k, n in all_originals.items() if n.attrib.get("translatable") != "false"}
        if not originals:
            continue
        target = resources / "values-it" / source.name
        assert target.is_file(), f"Missing {target}"
        translations = {n.attrib["name"]: n for n in ET.parse(target).getroot() if n.tag in ("string", "plurals")}
        assert originals.keys() == translations.keys(), f"Resource names differ: {source.name}"
        keep_english = {k for k, n in all_originals.items() if n.attrib.get("translatable") == "false"}
        assert not (keep_english & translations.keys()), f"Translated translatable=\"false\": {source.name}: {sorted(keep_english & translations.keys())}"
        for name, original in originals.items():
            translated = translations[name]
            assert original.tag == translated.tag, name
            assert [n.attrib for n in original] == [n.attrib for n in translated], name
            a = list(original) if len(original) else [original]
            b = list(translated) if len(translated) else [translated]
            for x, y in zip(a, b):
                pattern = r"%(?:\d+\$)?[dsf]"
                assert (y.text or "").strip(), f"Empty Italian: {name}"
                assert sorted(re.findall(pattern, x.text or "")) == sorted(re.findall(pattern, y.text or "")), name
            checked += 1
print(f"Italian resources checked: {checked}")
