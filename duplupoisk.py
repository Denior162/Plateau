from collections import defaultdict
import glob
import re


def main() -> None:
    files = [
        p
        for p in glob.glob("**/*.kt", recursive=True)
        if "/build/" not in p and not any(part.startswith(".") for part in p.split("/"))
    ]

    patterns = {
        "stringResource": re.compile(r"stringResource\([^)]+\)"),
        "elvis_fallback": re.compile(r"\?:\s*[^\n,)]+"),
        "when_arrow": re.compile(r"->\s*[^\n{]+"),
    }

    for name, rx in patterns.items():
        hits: dict[str, list[tuple[str, int, str]]] = defaultdict(list)
        for path in files:
            with open(path, encoding="utf-8", errors="ignore") as f:
                text = f.read()
            for idx, line in enumerate(text.splitlines(), 1):
                clean = " ".join(line.strip().split())
                for m in rx.finditer(clean):
                    val = m.group(0).strip().rstrip(",")
                    if len(val) >= 18:
                        hits[val].append((path, idx, clean))

        repeated = sorted(
            ((k, v) for k, v in hits.items() if len(v) >= 2),
            key=lambda kv: (-len(kv[1]), -len(kv[0])),
        )

        print(f"\n=== {name.upper()} (top 15) ===")
        for val, locs in repeated[:15]:
            print(f"\n[{len(locs)}x | {len(val)} chars] {val}")
            for path, ln, full in locs[:6]:
                print(f"   {path}:{ln}  ->  {full}")


if __name__ == "__main__":
    main()