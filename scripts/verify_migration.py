#!/usr/bin/env python3
"""Verify Room migration 1 -> 2 preserves user words, stats and settings.

Creates a version-1 database from the exported Room schema 1.json, inserts
representative user data, applies the SQL from AppDatabase.MIGRATION_1_2, and
checks the resulting schema against 2.json plus data integrity.
"""
import json
import re
import sqlite3
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SCHEMA_DIR = ROOT / 'app/schemas/com.example.adiektivdeklation.data.local.AppDatabase'
DB_SOURCE = ROOT / 'app/src/main/java/com/example/adiektivdeklation/data/local/AppDatabase.kt'
ASSET_DB = ROOT / 'app/src/main/assets/database/adjektivtrainer.db'


def create_schema(conn, schema):
    conn.execute(f"PRAGMA user_version = {schema['version']}")
    for entity in schema['entities']:
        conn.execute(entity['createSql'].replace('`${TABLE_NAME}`', f"`{entity['tableName']}`"))
        for idx in entity.get('indices', []):
            conn.execute(idx['createSql'].replace('`${TABLE_NAME}`', f"`{entity['tableName']}`"))
    conn.execute("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT NOT NULL)")
    conn.execute(
        "INSERT INTO room_master_table (id, identity_hash) VALUES (42, ?)",
        (schema['identityHash'],),
    )


def main():
    s1 = json.loads((SCHEMA_DIR / '1.json').read_text(encoding='utf-8'))['database']
    s2 = json.loads((SCHEMA_DIR / '2.json').read_text(encoding='utf-8'))['database']
    source = DB_SOURCE.read_text(encoding='utf-8')
    block = re.search(r'MIGRATION_1_2.*?override fun migrate\(db: SupportSQLiteDatabase\) \{(.*?)\n        \}',
                      source, re.S)
    assert block, 'MIGRATION_1_2 not found'
    statements = re.findall(r'db\.execSQL\(\s*(?:"""(.*?)"""\.trimIndent\(\)|"(.*?)")\s*\)',
                            block.group(1), re.S)
    sqls = [(a or b).strip() for a, b in statements]
    assert len(sqls) == 2, f'expected 2 migration statements, got {len(sqls)}'

    with tempfile.TemporaryDirectory() as tmp:
        path = Path(tmp) / 'migrated.db'
        conn = sqlite3.connect(path)
        create_schema(conn, s1)
        conn.execute(
            "INSERT INTO nouns (lemma, gender, plural, genitive, weak, category, level, translationRu, isUserCreated, isPriority, updatedAt) "
            "VALUES ('Meinwort', 'MASCULINE', 'Meinwörter', 'des Meinwortes', 0, 'object', 'A1', 'моё слово', 1, 1, 1000)"
        )
        conn.execute(
            "INSERT INTO exercise_stats (timestamp, caseName, gender, number, articleType, adjectiveLemma, nounLemma, "
            "prompt, correctAnswer, userAnswer, isCorrect, isDontKnow) "
            "VALUES (12345, 'DATIVE', 'MASCULINE', 'SINGULAR', 'DEFINITE', 'gut', 'Tisch', "
            "'p', 'guten', 'guten', 1, 0)"
        )
        conn.execute("INSERT INTO settings (key, value) VALUES ('seeded_v1', 'true')")
        conn.commit()

        for sql in sqls:
            conn.execute(sql.replace('`${TABLE_NAME}`', '`flashcard_progress`'))
        conn.commit()

        # Check schema matches exported version 2
        for entity in s2['entities']:
            expected = {f['columnName'] for f in entity['fields']}
            actual = {r[1] for r in conn.execute(f'PRAGMA table_info("{entity["tableName"]}")')}
            assert expected == actual, f"{entity['tableName']} columns mismatch: {expected ^ actual}"
        norm = lambda s: s.replace('IF NOT EXISTS ', '').replace(' ', '')
        expected_indices = {
            (e['tableName'], norm(i['createSql'].replace('`${TABLE_NAME}`', f"`{e['tableName']}`")))
            for e in s2['entities'] for i in e.get('indices', [])
        }
        actual_indices = {
            (r[1], norm(r[2]))
            for r in conn.execute("SELECT name, tbl_name, sql FROM sqlite_master WHERE type='index' AND sql IS NOT NULL")
        }
        for table, sql in expected_indices:
            assert any(t == table and s == sql for t, s in actual_indices), f'missing index {sql}'

        # Verify user data survived
        assert conn.execute("SELECT lemma, isUserCreated, isPriority FROM nouns WHERE lemma='Meinwort'").fetchone() == ('Meinwort', 1, 1)
        assert conn.execute("SELECT isCorrect FROM exercise_stats").fetchone() == (1,)
        assert conn.execute("SELECT value FROM settings WHERE key='seeded_v1'").fetchone() == ('true',)
        conn.execute(
            "INSERT INTO flashcard_progress (mode, wordId, box, dueAt, totalReviews, correctReviews, updatedAt) "
            "VALUES ('NOUN_DE_RU', 1, 2, 999999, 2, 2, 1000)"
        )
        conn.commit()
        print('migration 1 -> 2 OK: schema, indices, user noun, stats, settings, Leitner progress')
        conn.close()

    # Verify shipped asset DB matches version 2 schema & hash
    conn = sqlite3.connect(ASSET_DB)
    assert conn.execute('PRAGMA user_version').fetchone()[0] == int(s2['version'])
    assert conn.execute('SELECT identity_hash FROM room_master_table').fetchone()[0] == s2['identityHash']
    for entity in s2['entities']:
        expected = {f['columnName'] for f in entity['fields']}
        actual = {r[1] for r in conn.execute(f'PRAGMA table_info("{entity["tableName"]}")')}
        assert expected == actual, f"asset {entity['tableName']} columns mismatch"
    print('shipped asset DB OK: user_version=2, identity_hash matches 2.json, all columns match')


if __name__ == '__main__':
    main()
