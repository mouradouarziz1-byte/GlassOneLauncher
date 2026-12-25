#!/usr/bin/env python3
"""Print failed emulator tests in the CI log, where they can be read without downloading artifacts."""
from pathlib import Path
import xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]/"app/build/outputs/androidTest-results"
for report in sorted(root.rglob("TEST-*.xml")):
    for case in ET.parse(report).getroot().iter("testcase"):
        failures=case.findall("failure")+case.findall("error")
        print("FAIL" if failures else "PASS",case.get("classname"),case.get("name"),case.get("time")+"s")
        for failure in failures:print("\n".join((failure.text or "").splitlines()[:40]))
