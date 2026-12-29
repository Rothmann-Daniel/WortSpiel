#!/usr/bin/env python3
"""Build the pre-populated Room SQLite database in app/src/main/assets/database/.

Reads the latest Room-exported schema (app/schemas/.../<version>.json) and seed
JSON files from app/src/main/assets/seed/ so the SQL structure always matches
Room's expected identityHash.
"""
import json
import sqlite3
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SCHEMA_DIR = ROOT / 'app/schemas/com.example.adiektivdeklation.data.local.AppDatabase'
SCHEMA = max(SCHEMA_DIR.glob('*.json'), key=lambda p: int(p.stem))
SEED = ROOT / 'app/src/main/assets/seed'
OUT = ROOT / 'app/src/main/assets/database/adjektivtrainer.db'
OUT.parent.mkdir(parents=True, exist_ok=True)
if OUT.exists():
    OUT.unlink()

schema = json.loads(SCHEMA.read_text(encoding='utf-8'))['database']
version = int(schema['version'])
conn = sqlite3.connect(OUT)
conn.execute(f'PRAGMA user_version = {version}')
for entity in schema['entities']:
    sql = entity['createSql'].replace('`${TABLE_NAME}`', f"`{entity['tableName']}`")
    conn.execute(sql)
    for idx in entity.get('indices', []):
        isql = idx['createSql'].replace('`${TABLE_NAME}`', f"`{entity['tableName']}`")
        conn.execute(isql)
conn.execute('CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)')
conn.execute('INSERT OR REPLACE INTO room_master_table (id, identity_hash) VALUES (42, ?)', (schema['identityHash'],))

nouns = json.loads((SEED / 'nouns.json').read_text(encoding='utf-8'))
adjectives = json.loads((SEED / 'adjectives.json').read_text(encoding='utf-8'))
verbs = json.loads((SEED / 'verbs.json').read_text(encoding='utf-8'))

for n in nouns:
    conn.execute('INSERT INTO nouns (lemma,gender,plural,genitive,weak,category,level,translationRu,isUserCreated,isPriority,updatedAt) VALUES (?,?,?,?,?,?,?,?,0,0,0)',
                 (n['lemma'], n['gender'], n.get('plural'), n.get('genitive'), int(n.get('weak', False)), n['category'], n['level'], n['translationRu']))
for a in adjectives:
    conn.execute('INSERT INTO adjectives (lemma,translationRu,baseForm,irregularStem,undeclinable,categories,level,isUserCreated,isPriority,updatedAt) VALUES (?,?,?,?,?,?,?,0,0,0)',
                 (a['lemma'], a['translationRu'], a['baseForm'], a.get('irregularStem'), int(a.get('undeclinable', False)), ','.join(a.get('categories', [])), a['level']))
for v in verbs:
    conn.execute('INSERT INTO verbs (infinitive,translationRu,praesens3,perfekt,praeteritum,auxiliary,separablePrefix,reflexive,government,level,isUserCreated,isPriority,updatedAt) VALUES (?,?,?,?,?,?,?,?,?,?,0,0,0)',
                 (v['infinitive'], v['translationRu'], v.get('praesens3'), v['perfekt'], v['praeteritum'], v['auxiliary'], v.get('separablePrefix'), int(v.get('reflexive', False)), v.get('government'), v['level']))
conn.execute('INSERT INTO settings (key,value) VALUES (?,?)', ('seeded_v1', 'true'))
conn.commit()
conn.close()
print(f'Built {OUT.relative_to(ROOT)}: {len(nouns)} nouns, {len(adjectives)} adjectives, {len(verbs)} verbs')
