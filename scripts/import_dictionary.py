#!/usr/bin/env python3
"""Import and validate dictionary CSV/JSON data.

Usage:
  python3 scripts/import_dictionary.py --type nouns --input path/to/nouns.csv --report
  python3 scripts/import_dictionary.py --type verbs --input path/to/verbs.json --merge

Expected columns/keys:
  nouns: lemma, gender, plural, genitive, weak, category, level, translationRu
  adjectives: lemma, translationRu, baseForm, irregularStem, undeclinable, categories, level
  verbs: infinitive, translationRu, praesens3, perfekt, praeteritum, auxiliary,
         separablePrefix, reflexive, government, level

Validation: duplicates, empty required fields, invalid gender/auxiliary,
verbs must have all three forms. Problem rows are counted as "requires manual review"
and are NOT silently inserted.
"""
import argparse
import csv
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SEED = ROOT / 'app/src/main/assets/seed'
VALID_GENDERS = {'MASCULINE', 'FEMININE', 'NEUTER'}
VALID_AUX = {'haben', 'sein', 'haben/sein'}
LEVELS = {'A1', 'A2', 'B1', 'B2'}

FILES = {
    'nouns': ('nouns.json', ['lemma', 'gender', 'category', 'level', 'translationRu']),
    'adjectives': ('adjectives.json', ['lemma', 'translationRu', 'baseForm', 'categories', 'level']),
    'verbs': ('verbs.json', ['infinitive', 'translationRu', 'perfekt', 'praeteritum', 'auxiliary', 'level']),
}


def load_rows(path: Path):
    if path.suffix.lower() == '.json':
        data = json.loads(path.read_text(encoding='utf-8'))
        if isinstance(data, dict) and 'rows' in data:
            data = data['rows']
        return data
    with path.open(encoding='utf-8-sig', newline='') as f:
        return list(csv.DictReader(f))


def validate(kind: str, rows: list, check_existing: bool = True):
    _, required = FILES[kind]
    errors = []
    clean = []
    seen = set()

    # existing keys from seed to prevent duplicate imports
    existing_file, _ = FILES[kind]
    existing = json.loads((SEED / existing_file).read_text(encoding='utf-8'))
    if check_existing:
        if kind == 'nouns':
            existing_keys = {(r['lemma'].strip(), r['gender'].strip()) for r in existing}
        elif kind == 'adjectives':
            existing_keys = {r['lemma'].strip().lower() for r in existing}
        else:
            existing_keys = {(r['infinitive'].strip(), r['perfekt'].strip()) for r in existing}
    else:
        existing_keys = set()

    for idx, raw in enumerate(rows, start=1):
        row = {k: (str(v).strip() if v is not None else '') for k, v in raw.items()}
        problems = []
        for key in required:
            if key not in row or not row[key]:
                problems.append(f'empty:{key}')
        if kind == 'nouns':
            if row.get('gender') not in VALID_GENDERS:
                problems.append(f'invalid gender:{row.get("gender")}')
            if row.get('level') not in LEVELS:
                problems.append(f'invalid level:{row.get("level")}')
            key = (row.get('lemma', ''), row.get('gender', ''))
        elif kind == 'adjectives':
            cats = row.get('categories', '')
            if isinstance(cats, str):
                row['categories'] = [c.strip() for c in cats.replace(';', ',').split(',') if c.strip()]
            if not row['categories']:
                problems.append('empty:categories')
            if row.get('level') not in LEVELS:
                problems.append(f'invalid level:{row.get("level")}')
            row['undeclinable'] = str(row.get('undeclinable', 'false')).lower() in {'1', 'true', 'yes'}
            row['irregularStem'] = row.get('irregularStem') or None
            row['plural'] = None
            row['genitive'] = None
            key = row.get('lemma', '').lower()
        else:
            if row.get('auxiliary') not in VALID_AUX:
                problems.append(f'invalid auxiliary:{row.get("auxiliary")}')
            if row.get('level') not in LEVELS:
                problems.append(f'invalid level:{row.get("level")}')
            for form in ('praesens3', 'perfekt', 'praeteritum'):
                if not row.get(form):
                    problems.append(f'empty:{form}')
            row['reflexive'] = str(row.get('reflexive', 'false')).lower() in {'1', 'true', 'yes'}
            for opt in ('separablePrefix', 'government', 'praesens3'):
                row[opt] = row.get(opt) or None
            key = (row.get('infinitive', ''), row.get('perfekt', ''))

        if key in seen or key in existing_keys:
            problems.append('duplicate')
        seen.add(key)
        if problems:
            errors.append({'row': idx, 'data': row, 'problems': problems})
        else:
            clean.append(row)
    return clean, errors


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--type', required=True, choices=list(FILES))
    ap.add_argument('--input', required=True)
    ap.add_argument('--merge', action='store_true', help='append valid rows to seed JSON')
    ap.add_argument('--report', action='store_true', help='write manual_review_report.json')
    ap.add_argument('--check-existing', action='store_true', help='reject rows already present in seed JSON')
    args = ap.parse_args()

    rows = load_rows(Path(args.input))
    clean, errors = validate(args.type, rows, check_existing=args.check_existing)
    existing_file, _ = FILES[args.type]
    target = SEED / existing_file
    existing = json.loads(target.read_text(encoding='utf-8'))
    if args.merge and clean:
        next_id = max((r.get('id', 0) for r in existing), default=0) + 1
        for r in clean:
            r['id'] = next_id
            next_id += 1
        existing.extend(clean)
        target.write_text(json.dumps(existing, ensure_ascii=False, indent=2), encoding='utf-8')

    report = {
        'type': args.type,
        'input': args.input,
        'input_rows': len(rows),
        'valid_imported': len(clean),
        'requires_manual_review': len(errors),
        'seed_total_after': len(existing) if args.merge else len(existing),
        'errors': errors[:200]
    }
    print(json.dumps({k: v for k, v in report.items() if k != 'errors'}, ensure_ascii=False, indent=2))
    if args.report:
        out = SEED / f'manual_review_report_{args.type}.json'
        out.write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding='utf-8')


if __name__ == '__main__':
    main()
