"""Join public evaluation records to tracked experimental protocols and findings."""

import json
import re
import subprocess
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
DOCS = ROOT / "docs/evidence"


def plain(text, redact, limit=220):
    text = re.sub(r"\[([^\]]+)\]\([^)]*\)", r"\1", text)
    text = redact(" ".join(text.replace("**", "").replace("`", "").split()))
    return text if len(text) <= limit else text[:limit].rsplit(" ", 1)[0] + "…"


def rows(text, redact):
    # Keep a row only when the report explicitly names both the observation and criterion.
    columns = {}
    for line in text.splitlines():
        if not line.startswith("|"):
            columns = {}
            continue
        cells = [plain(x, redact) for x in line.strip("|").split("|")]
        if "Mark" in cells and "The count" in cells:
            columns = {s: i for i, s in enumerate(cells)}
        elif (
            columns
            and re.match(r"^[A-Z]+-\d", cells[0])
            and len(cells) > max(columns.values())
        ):
            yield [
                cells[0],
                cells[columns["Mark"]],
                cells[columns["The count"]],
                cells[-1] if cells[-1] != cells[columns["Mark"]] else "",
            ]


def read_doc(path):
    if (
        not re.fullmatch(r"[A-Za-z0-9_./-]+\.md", path)
        or ".." in path
        or path.startswith("/")
    ):
        return ""
    file = DOCS / path
    if (
        not file.is_file()
        or file.is_symlink()
        or not file.resolve().is_relative_to(DOCS)
        or file.stat().st_size > 2000000
    ):
        return ""
    return file.read_text()


def commits(sha, base, redact):
    if not re.fullmatch("[0-9a-f]{40}", sha):
        return []

    def git(*args):
        return subprocess.run(
            ["git", "--no-lazy-fetch", *args],
            cwd=ROOT,
            capture_output=True,
            text=True,
            errors="replace",
        )

    if git("merge-base", "--is-ancestor", sha, "HEAD").returncode:
        return []
    rev = sha + "^1.." + sha
    if (
        re.fullmatch("[0-9a-f]{40}", base)
        and not git("merge-base", "--is-ancestor", base, sha).returncode
    ):
        rev = base + ".." + sha
    lines = git(
        "log", "--no-merges", "-40", "--format=%H %s", rev, "--", "*/src/main/java/*"
    ).stdout
    return [
        [s[:40], plain(s[41:].replace("[skip ci]", ""), redact, 155)]
        for s in lines.splitlines()
        if re.match("^[0-9a-f]{40} [A-Z]+-[0-9]", s)
    ]


def enrich(batches, runs, redact):
    studies = json.loads((HERE / "studies.json").read_text())
    sections = {}
    for block in re.split(r"(?m)^### ", read_doc("E-40.md"))[1:]:
        header, _, body = block.partition("\n")
        for name in re.findall(r"`(e40[ac][\w-]+)`", header):
            sections[name] = (
                plain(header, redact),
                plain(body.strip().split("\n\n")[0], redact, 360),
            )
    previous = {}
    for b in sorted(batches, key=lambda b: b["date"]):
        b.pop("experiment", None)
        run = runs.get(int(b["id"]), {}) if b["id"].isdigit() else {}
        sha = run.get("buildSha") or ""
        name = b["name"]
        if (
            b["incomplete"]
            or run.get("priorAttempt")
            or not re.fullmatch(r"[a-zA-Z0-9._-]+", name)
        ):
            continue
        record = {}
        for item in studies:
            if (
                item["runs"].get(b["id"])
                and sha.startswith(item["runs"][b["id"]])
                and run.get("attempt") == 1
            ):
                record.update({k: v for k, v in item.items() if k != "runs"})
                break
        if record.pop("stagedRun", None) == b["id"]:
            b["kind"] = "staged"
        folder = "eval/" + name + "/"
        notes = read_doc(folder + "notes.md")
        card = read_doc(folder + "card.md")
        matched = bool(
            run.get("attempt") == 1 and b["id"] in notes and sha and sha[:8] in notes
        )
        if matched:
            record["report"] = folder + "notes.md"
            headline = re.search(r"(?m)^\*\*([^\n*]+)\*\*$", notes[:1500])
            if headline and "purpose" not in record:
                record["excerpt"] = plain(headline[1], redact)
            marks = list(rows(notes, redact))[:40]
            if marks:
                record["marks"] = marks
        if (
            run.get("attempt") == 1
            and card
            and sha
            and sha[:9] in card
            and (matched or sha in card)
        ):
            record["card"] = folder + "card.md"
            for line in card.splitlines():
                if line.startswith("| In it, new since"):
                    record.setdefault("change", plain(line.split("|")[2], redact))
                if line.startswith("| **The number"):
                    record.setdefault("purpose", plain(line.split("|")[2], redact))
            targets = list(rows(card, redact))
            if targets:
                record.setdefault(
                    "purpose", "Measure " + " · ".join(t[2] for t in targets[:2])
                )
        if not run and name in sections and not b.get("archived"):
            record.update(excerpt=sections[name][1], report="E-40.md")
        if (
            not run
            and notes
            and b["id"].startswith("docs/evidence/" + folder + "summary.")
        ):
            record["report"] = folder + "notes.md"
            status = re.search(r"(?im)^Status: (.+(?:\n[^\n#|*-].+)*)", notes)
            if status:
                record["excerpt"] = plain(status[1], redact, 350)
                if "where rung c stands" in status[1]:
                    record["purpose"] = (
                        "Measure current performance against rung C criteria"
                    )
                    record["change"] = "Baseline measurement with no code change."
            read = re.search(r"(?im)^\*\*The read:\*\* (.+)", notes)
            if read:
                record["excerpt"] = plain(read[1], redact)
        if sha and run and b["kind"] == "earned":
            key = (b["scenario"], tuple(sorted(w["seed"] for w in b["worlds"])))
            base = previous.get(key, "")
            changes = commits(sha, base, redact)
            if changes:
                record["commits"] = changes
            previous[key] = sha
        if record:
            b["experiment"] = record
