"""Invoke the two deployed hello handlers and export Lambda REPORT metrics."""
import base64
import csv
import json
import re
import subprocess
import sys
import tempfile
from pathlib import Path

if len(sys.argv) != 3:
    sys.exit("python3 scripts/compare.py SPRING_FUNCTION_NAME NATIVE_FUNCTION_NAME")

writer = csv.writer(sys.stdout)
writer.writerow(["function", "run", "init_ms", "duration_ms", "billed_ms", "max_memory_mb"])
with tempfile.TemporaryDirectory() as directory:
    output = Path(directory) / "response.json"
    for run in range(1, 6):
        for name in sys.argv[1:]:
            response = json.loads(subprocess.check_output([
                "aws", "lambda", "invoke", "--function-name", name, "--log-type", "Tail",
                "--payload", "fileb://events/hello.json", "--output", "json", str(output)
            ]))
            if response.get("FunctionError") or json.loads(output.read_text()) != "Hello Anna":
                sys.exit(f"Unerwartete Antwort von {name}: {output.read_text()}")
            logs = base64.b64decode(response["LogResult"]).decode(errors="replace")
            report = next(line for line in logs.splitlines() if line.startswith("REPORT "))

            def metric(label):
                match = re.search(r"(?:^|\t)" + label + r":\s*([0-9.]+)", report)
                return match.group(1) if match else ""

            writer.writerow([name, run, metric("Init Duration"), metric("Duration"),
                             metric("Billed Duration"), metric("Max Memory Used")])
