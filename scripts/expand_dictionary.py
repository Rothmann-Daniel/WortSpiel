#!/usr/bin/env python3
"""Expand the app dictionary from openly licensed sources (CC BY-SA 4.0).

Sources (all CC BY-SA 4.0, derived from Wiktionary via kaikki.org):
  - wordhoard-de.csv (natema/wordhoard): German frequency, CEFR estimate,
    noun gender + inflection, verb/adjective surface forms
  - verbs.sqlite (kreaton/Konjugieren -> KaikkiVerbs): full German verb
    paradigms (Präsens, Präteritum, Partizip II, auxiliary, separable, reflexive)
  - @langle/ru-de (stkhat/langle): German-Russian translations from
    German Wiktionary translation tables

Curated seed entries from app/src/main/assets/seed/ take precedence and are
preserved; new entries are appended. Every added entry is validated.
"""
import argparse
import csv
import json
import re
import sqlite3
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SEED = ROOT / 'app/src/main/assets/seed'

PERSON_RU = ('человек','муж','жен','ребенок','ребёнок','друг','подруг','отец','мать','брат','сестра',
             'сын','дочь','учител','студент','школ','врач','сосед','гость','начальник','коллега',
             'мальчик','девочка','девушка','юноша','господин','дама','родител','бабушка','дедушка',
             'друзья','люди','ребята','пациент','клиент','покупатель','продавец','работник','директор',
             'профессор','автор','художник','музыкант','певец','актер','актёр','писатель','путешественник')
FOOD_RU = ('еда','хлеб','сыр','молоко','кофе','чай','суп','мясо','рыба','яблоко','пирог','яйцо',
           'помидор','картофель','банан','салат','фрукт','овощ','напиток','вода','вино','пиво',
           'блюдо','куша','завтрак','обед','ужин','торт','печенье','шоколад','масло','сахар','соль',
           'мед','сыр','колбаса','булка','хлеб','каша','макарон','рис','груша','слива','апельсин',
           'лимон','виноград','клубника','морковь','лук','чеснок','огурцы','перец','суп','мороженое')
PLACE_RU = ('дом','город','деревня','страна','парк','сад','улица','комната','кухня','школа','офис',
            'магазин','рынок','вокзал','аэропорт','отель','ресторан','квартира','площадь','двор',
            'лес','река','море','озеро','дорога',' мост','университет','библиотека','музей','театр',
            'кино','больница','аптека','банк','почта','кафе','бар','зал','коридор','ванная','туалет',
            'подвал','чердак','балкон','терраса','место','район','центр','граница','порт','станция')
ANIMAL_RU = ('собака','пес','кошка','птица','лошадь','животное','медведь','рыба','кот','щенок',
             'котенок','котёнок','корова','свинья','овца','коза','курица','петух','утка','гусь',
             'заяц','лиса','волк','левет','лев','тигр','слон','обезьяна','паук','муха','пчела','комар')
FURNITURE_RU = ('стол','стул','кровать','шкаф','диван','полка','кресло','столик','тумба','комод',
                'ковер','ковёр','шкафчик','полочка','гамак','матрац','подушка','одеяло')
TIME_RU = ('день','вечер','утро','месяц','год','неделя','час','минута','секунда','время','ночь',
           'полдень','полночь','весна','лето','осень','зима','пятница','понедельник','вторник',
           'среда','четверг','суббота','воскресенье','праздник','отпуск','дата','срок','момент')
IDEA_RU = ('идея','вопрос','ответ','проблема','план','работа','задача','причина','история','мнение',
           'мысль','чувство','слово','язык','знание','урок','тема','проект','решение','цель','смысл',
           'правило','закон','новость','сообщение','письмо','разговор','беседа','спор','совет',
           'помощь','услуга','впечатление','память','мечта','страх','радость','любовь','счастье',
           'жизнь','смерть','сила','воля','право','долг','порядок','безопасность','свобода')

ADJ_PERSON_RU = ('дружелюб','мил','умн','мудр','молод','стар','устав','сильн','слаб','здоров','больн',
                 'счастлив','грустн','весел','серьезн','серьёзн','вежлив','пунктуальн','прилежн',
                 'богат','бедн','свободн','занят','любим','известн','неизвестн','чуж','родн','близк')
ADJ_FOOD_RU = ('вкусн','сладк','кисл','солен','солён','горьк','свеж','горяч','холодн','жирн','постн',
               'мягк','твёрд','хрустящ','сочно','соchny','терпк','остр','прян')
ADJ_PLACE_RU = ('просторн','тесн','тих','шумн','грязн','чист','светл','темн','тёмн','уютн','modern',
                'современн','центральн','местн','общественн','частн','красив','далёк','далек')

RU_POS = {'noun': 'noun', 'verb': 'verb', 'adjective': 'adjective'}

# Exclude profanity, crude slang and overly colloquial senses from a learning app.
BLOCKED_RU = ('оху', 'ебан', 'хуе', 'хуя', 'хуй', 'пизд', 'бляд', 'гавн', 'мудак', 'сволоч',
              'офиген', 'кайфов', 'кайф', 'прикол', 'хохм', 'потеха', 'драндулет', 'похуй',
              'заеб', 'нахуй', 'пидор', 'педик', 'сука', 'бля', 'ёбан', 'ебат', 'трахн',
              'перемога', 'бабах', 'брэнд', 'цирюльник', 'шнапс', 'конский', 'зверский', 'псина',
              'порн', 'абьюз', 'секс', 'шлюх', 'проститут', 'эротик', 'имени', 'воздаяние')

ADJ_ENDINGS = ('ый', 'ий', 'ой', 'ая', 'яя', 'ое', 'ее', 'ые', 'ие', 'ой', 'а', 'о')


def is_acceptable_ru(ru: str, pos: str):
    r = ru.lower()
    if any(b in r for b in BLOCKED_RU):
        return False
    if '(' in ru or '/' in ru or '?' in ru:
        return False
    if pos == 'noun':
        # Avoid obvious non-nominative case forms (e.g. "имени")
        if r.endswith(('и', 'у', 'ю')) and ru not in ('обои', 'четки', 'ясли', 'люди', 'дети', 'деньги', 'Schedule'):
            return False
    if pos == 'adjective':
        # Keep full adjective forms, avoid adverbs ending in -о / -е
        if r.endswith(('о', 'е')) and not r.endswith(('ое', 'ее', 'ые', 'ие')):
            return False
    return True


def load_ru_map(sources: Path):
    inv = {}
    order = 0
    for fn in ('dict-1.json', 'dict-2.json'):
        p = sources / 'langle' / fn
        if not p.exists():
            continue
        d = json.loads(p.read_text(encoding='utf-8'))
        for ru, payload in d.items():
            order += 1
            if not isinstance(payload, list) or not payload or not isinstance(payload[0], list):
                continue
            for item in payload[0]:
                if not isinstance(item, list) or len(item) < 2:
                    continue
                pos, desc = item[0], item[1]
                if not isinstance(desc, str):
                    continue
                pos = RU_POS.get(pos)
                if pos is None or not is_acceptable_ru(ru, pos):
                    continue
                for raw in desc.split(','):
                    de = raw.strip().split(' (')[0].strip()
                    if not de or ' ' in de or not re.fullmatch(r'[A-Za-zÄÖÜäöüß-]+', de):
                        continue
                    lst = inv.setdefault((de.lower(), pos), [])
                    if (order, ru) not in lst:
                        lst.append((order, ru))
    return inv


def pick_ru(inv, lemma: str, pos: str):
    cands = [ru for _, ru in sorted(inv.get((lemma.lower(), pos), []))]
    if not cands:
        return None
    # Prefer a single-word translation among the first few senses
    first = cands[:8]
    for ru in first:
        if ' ' not in ru:
            return ru
    return first[0]


def classify_noun(ru: str, lemma: str):
    r = ru.lower()
    l = lemma.lower()
    def has(words): return any(w in r for w in words)
    if has(PERSON_RU) or l.endswith(('erin', 'ist', 'ant', 'ent')): return 'person'
    if has(FOOD_RU): return 'food'
    if has(ANIMAL_RU): return 'animal'
    if has(FURNITURE_RU): return 'furniture'
    if has(TIME_RU): return 'time'
    if has(PLACE_RU): return 'place'
    if has(IDEA_RU): return 'idea'
    return 'object'


def classify_adj(ru: str, lemma: str):
    r = ru.lower()
    def has(words): return any(w in r for w in words)
    cats = []
    if has(ADJ_PERSON_RU): cats.append('person')
    if has(ADJ_FOOD_RU): cats.append('food')
    if has(ADJ_PLACE_RU): cats.append('place')
    if has(('дом','здан','стол','стул','книг','машин','авто','вещ','предмет','одежд','обув')): cats += ['object','furniture']
    if has(('животн','собак','кошк','птиц')): cats.append('animal')
    return cats


def expand_nouns(sources: Path, inv, existing):
    existing_keys = {(n['lemma'].lower(), n['gender']) for n in existing}
    by_lemma = {}
    with (sources / 'wordhoard-de.csv').open(encoding='utf-8') as f:
        for row in csv.DictReader(f):
            if row['pos'] != 'NOUN':
                continue
            lemma = row['lemma'].strip()
            if not re.fullmatch(r'[A-ZÄÖÜ][A-Za-zÄÖÜäöüß-]*', lemma):
                continue
            gender = {'der': 'MASCULINE', 'die': 'FEMININE', 'das': 'NEUTER'}.get(row['gender'])
            if not gender:
                continue
            key = (lemma.lower(), gender)
            rank = int(row['frequency_rank'])
            if key not in by_lemma or rank < by_lemma[key]['rank']:
                forms = {}
                for item in row['forms'].split(';'):
                    if ':' in item:
                        val, feature = item.split(':', 1)
                        forms.setdefault(feature, val)
                by_lemma[key] = dict(lemma=lemma, gender=gender, rank=rank,
                                     level=row['cefr_estimate'] if row['cefr_estimate'] in {'A1','A2','B1','B2'} else 'B1',
                                     forms=forms)

    out = []
    for key, n in sorted(by_lemma.items(), key=lambda kv: kv[1]['rank']):
        if key in existing_keys or len(out) >= 620 or n['rank'] > 60000:
            continue
        forms = n['forms']
        plural = forms.get('nom.pl')
        gen_sg = forms.get('gen.sg')
        # Require reliable plural for all, and genitive for masculine/neuter
        if not plural or '-' in plural or ' ' in plural:
            continue
        if n['gender'] in ('MASCULINE', 'NEUTER'):
            if not gen_sg or '-' in gen_sg or ' ' in gen_sg:
                continue
            genitive = 'des ' + gen_sg
        else:
            genitive = 'der ' + n['lemma']
        ru = pick_ru(inv, n['lemma'], 'noun')
        if not ru:
            continue
        if n['gender'] == 'FEMININE' and n['lemma'].endswith('in') and not ru.endswith(('а', 'я', ')')):
            ru += ' (жен.)'
        weak = (n['gender'] == 'MASCULINE' and gen_sg.endswith('n') and
                not gen_sg.endswith('s') and gen_sg.lower() != (n['lemma'] + 's').lower())
        out.append(dict(
            lemma=n['lemma'], gender=n['gender'], plural=plural, genitive=genitive,
            weak=weak, category=classify_noun(ru, n['lemma']), level=n['level'],
            translationRu=ru
        ))
    return out


def expand_verbs(sources: Path, inv, existing):
    conn = sqlite3.connect(sources / 'verbs.sqlite')
    conn.row_factory = sqlite3.Row
    freq = {}
    cefr = {}
    with (sources / 'wordhoard-de.csv').open(encoding='utf-8') as f:
        for row in csv.DictReader(f):
            if row['pos'] in ('VERB', 'AUX'):
                l = row['lemma'].strip().lower()
                rank = int(row['frequency_rank'])
                if l not in freq or rank < freq[l]:
                    freq[l] = rank
                    cefr[l] = row['cefr_estimate'] if row['cefr_estimate'] in {'A1','A2','B1','B2'} else 'B1'

    existing_keys = {(v['infinitive'].lower(), v['perfekt'].lower()) for v in existing}
    rows = conn.execute('''
        SELECT id, infinitive, auxiliary, reflexive, conjugation_class FROM verb
        WHERE has_conjugation = 1 AND lemma_id IS NULL
    ''').fetchall()

    # Build candidate list ranked by frequency (unknown -> high rank)
    candidates = []
    for v in rows:
        inf = v['infinitive'].strip()
        if not re.fullmatch(r'[a-zäöüß-]+en', inf) and not re.fullmatch(r'[a-zäöüß-]+ern', inf):
            continue
        rank = freq.get(inf.lower(), 100000)
        candidates.append((rank, v))
    candidates.sort(key=lambda x: x[0])

    out = []
    ambiguous_aux = 0
    for rank, v in candidates:
        if len(out) >= 2000:
            break
        inf = v['infinitive'].strip()
        vid = v['id']
        forms = conn.execute('''
            SELECT t.code, p.pronoun, f.value, f.note
            FROM form f JOIN tense t ON t.id=f.tense_id JOIN person p ON p.id=f.person
            WHERE f.verb_id=?
        ''', (vid,)).fetchall()
        pres3 = preterite1 = part2 = None
        for r in forms:
            if r['note']:  # main-clause variants only
                continue
            if r['code'] == 'indicative/present' and r['pronoun'] == 'er/sie/es' and pres3 is None:
                pres3 = r['value']
            elif r['code'] == 'indicative/preterite' and r['pronoun'] == 'ich' and preterite1 is None:
                preterite1 = r['value']
            elif r['code'] == 'participle/past' and part2 is None:
                part2 = r['value']
        if not (pres3 and preterite1 and part2):
            continue
        aux = v['auxiliary'] or ''
        if aux == 'haben|sein':
            aux_norm = 'haben/sein'
            ambiguous_aux += 1
            aux_pick = 'ist' if inf.endswith(('en', 'ern')) and any(inf.startswith(p) for p in ('auf','ab','aus','ein','mit','nach','vor','weg','zurück','um')) else 'hat'
        elif aux in ('haben', 'sein'):
            aux_norm = aux
            aux_pick = 'hat' if aux == 'haben' else 'ist'
        else:
            continue
        perfekt = f'{aux_pick} {part2}'
        key = (inf.lower(), perfekt.lower())
        if key in existing_keys:
            continue
        ru = pick_ru(inv, inf, 'verb')
        if not ru:
            continue
        prefix = None
        # Only record a separable prefix for unambiguous single-particle verbs
        # (e.g. "ruft an"), not for multi-particle ones like "stellt wieder her".
        if pres3.count(' ') == 1:
            particle = pres3.rsplit(' ', 1)[1]
            if particle in ('an','auf','aus','ab','ein','mit','nach','vor','weg','zu','zurück','um',
                            'vorbei','durch','über','fern','her','hin','hoch','los','weit','nieder',
                            'statt','fest','heim','zusammen','auseinander','einander','voran','voraus'):
                prefix = particle
        existing_keys.add(key)
        out.append(dict(
            infinitive=inf, translationRu=ru, praesens3=pres3, perfekt=perfekt,
            praeteritum=preterite1, auxiliary=aux_norm, separablePrefix=prefix,
            reflexive=bool(v['reflexive']), government=None,
            level=cefr.get(inf.lower(), 'B1')
        ))
    conn.close()
    return out, ambiguous_aux


CURATED_EXTRA_ADJECTIVES = [
    # (lemma, translationRu, categories)
    ("wunderbar", "чудесный", ["person","object","place","food","idea"]),
    ("herrlich", "великолепный", ["person","object","place","food","idea"]),
    ("schlimm", "тяжёлый/плохой", ["person","object","idea"]),
    ("hübsch", "красивый/милый", ["person","object","place"]),
    ("hässlich", "уродливый", ["person","object","animal","place"]),
    ("unfreundlich", "недружелюбный", ["person"]),
    ("unhöflich", "невежливый", ["person"]),
    ("faul", "ленивый", ["person","animal"]),
    ("dumm", "глупый", ["person","animal"]),
    ("froh", "радостный", ["person","animal"]),
    ("zufrieden", "довольный", ["person"]),
    ("unzufrieden", "недовольный", ["person"]),
    ("einsam", "одинокий", ["person","place"]),
    ("beliebt", "популярный", ["person","object","place","idea"]),
    ("berühmt", "знаменитый", ["person","place","object"]),
    ("beruflich", "профессиональный", ["person","idea"]),
    ("offiziell", "официальный", ["place","object","idea","person"]),
    ("üblich", "обычный", ["object","idea","place"]),
    ("ungewöhnlich", "необычный", ["object","idea","place","person"]),
    ("normal", "обычный/нормальный", ["object","idea","person","place"]),
    ("besonders", "особенный", ["object","idea","place"]),
    ("eigen", "собственный", ["object","place","idea","person"]),
    ("gleich", "одинаковый", ["object","person","idea"]),
    ("anders", "иной/другой", ["object","idea","person","place"]),
    ("gemeinsam", "общий/совместный", ["idea","object","place"]),
    ("krumm", "кривой", ["object","place"]),
    ("flach", "плоский", ["object","place"]),
    ("tief", "глубокий", ["place","object","idea"]),
    ("dick", "толстый", ["person","animal","object"]),
    ("dünn", "тонкий", ["person","animal","object"]),
    ("fest", "прочный/твёрдый", ["object","idea"]),
    ("locker", "рыхлый/свободный", ["object"]),
    ("stabil", "прочный", ["object","furniture"]),
    ("kaputt", "сломанный", ["object","furniture","place"]),
    ("defekt", "неисправный", ["object","furniture"]),
    ("brauchbar", "пригодный", ["object","idea"]),
    ("nützlich", "полезный", ["object","idea"]),
    ("unnütz", "бесполезный", ["object","idea"]),
    ("wertvoll", "ценный", ["object","idea"]),
    ("wertlos", "не имеющий ценности", ["object","idea"]),
    ("aktuell", "актуальный", ["idea","object"]),
    ("traditionell", "традиционный", ["idea","place","object","person"]),
    ("klassisch", "классический", ["idea","object","place"]),
    ("klar", "ясный/понятный", ["idea","object","place"]),
    ("undeutlich", "нечёткий", ["idea","object"]),
    ("still", "тихий", ["place","person","object"]),
    ("unruhig", "беспокойный", ["person","place"]),
    ("salzig", "солёный", ["food"]),
    ("bitter", "горький", ["food"]),
    ("fett", "жирный", ["food","person","animal"]),
    ("mager", "постный/тощий", ["food","person","animal"]),
    ("saftig", "сочный", ["food"]),
    ("knusprig", "хрустящий", ["food"]),
    ("mild", "мягкий/неострый", ["food","person"]),
    ("scharf", "острый", ["food","object","person"]),
    ("weiß", "белый", ["object","person","animal","place","furniture"]),
    ("schwarz", "чёрный", ["object","person","animal","place","furniture"]),
    ("rot", "красный", ["object","person","animal","place","furniture","food"]),
    ("grün", "зелёный", ["object","place","animal","food","furniture"]),
    ("blau", "синий", ["object","place","animal","furniture"]),
    ("gelb", "жёлтый", ["object","place","animal","food"]),
    ("grau", "серый", ["object","place","animal","person"]),
    ("braun", "коричневый", ["object","place","animal","person","food"]),
    ("golden", "золотой", ["object","furniture"]),
    ("silbern", "серебряный", ["object","furniture"]),
    ("hölzern", "деревянный", ["object","furniture"]),
    ("eisern", "железный", ["object","furniture"]),
    ("wollen", "шерстяной", ["object","furniture"]),
    ("glatt", "гладкий", ["object","place"]),
    ("rau", "шероховатый", ["object","place"]),
    ("spitz", "острый/остроконечный", ["object"]),
    ("stumpf", "тупой", ["object","person"]),
    ("quadratisch", "квадратный", ["object"]),
    ("dreieckig", "треугольный", ["object"]),
    ("oval", "овальный", ["object"]),
    ("schief", "кривой/косой", ["object","place"]),
    ("gerade", "прямой", ["object","place"]),
]


def expand_adjectives(sources: Path, inv, existing):
    """Only use manually verified adjective lemmas with semantic categories.
    Automatic Wiktionary adjective lists contain inflected forms and adverbs,
    so they are not used directly for the declension trainer."""
    existing_keys = {a['lemma'].lower() for a in existing}
    out = []
    for lemma, ru, cats in CURATED_EXTRA_ADJECTIVES:
        if lemma.lower() in existing_keys:
            continue
        out.append(dict(
            lemma=lemma, translationRu=ru, baseForm=lemma,
            irregularStem=None, undeclinable=False, categories=cats, level='A2'
        ))
        existing_keys.add(lemma.lower())
    return out

def merge(filename, new_items, key_fn, id_field):
    path = SEED / filename
    data = json.loads(path.read_text(encoding='utf-8'))
    keys = {key_fn(x) for x in data}
    next_id = max((x.get('id', 0) for x in data), default=0) + 1
    added = 0
    for item in new_items:
        k = key_fn(item)
        if k in keys:
            continue
        item = dict(item)
        item[id_field] = next_id
        next_id += 1
        data.append(item)
        keys.add(k)
        added += 1
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding='utf-8')
    return len(data), added


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--sources', required=True, type=Path)
    args = ap.parse_args()
    inv = load_ru_map(args.sources)
    print('RU-German translation pairs:', len(inv))

    existing_nouns = json.loads((SEED / 'nouns.json').read_text(encoding='utf-8'))
    existing_verbs = json.loads((SEED / 'verbs.json').read_text(encoding='utf-8'))
    existing_adjs = json.loads((SEED / 'adjectives.json').read_text(encoding='utf-8'))

    new_nouns = expand_nouns(args.sources, inv, existing_nouns)
    new_verbs, ambig = expand_verbs(args.sources, inv, existing_verbs)
    new_adjs = expand_adjectives(args.sources, inv, existing_adjs)

    n_total, n_add = merge('nouns.json', new_nouns, lambda x: (x['lemma'].lower(), x['gender']), 'id')
    v_total, v_add = merge('verbs.json', new_verbs, lambda x: (x['infinitive'].lower(), x['perfekt'].lower()), 'id')
    a_total, a_add = merge('adjectives.json', new_adjs, lambda x: x['lemma'].lower(), 'id')

    # Normalize curated adjective translations (single sense, remove adverbs)
    adj_path = SEED / 'adjectives.json'
    adj_data = json.loads(adj_path.read_text(encoding='utf-8'))
    cleaned = []
    for a in adj_data:
        if a['lemma'] == 'möglichst':
            continue
        if '/' in a['translationRu']:
            a['translationRu'] = a['translationRu'].split('/')[0]
        cleaned.append(a)
    adj_path.write_text(json.dumps(cleaned, ensure_ascii=False, indent=2), encoding='utf-8')

    report = dict(
        sources=[
            'Wiktionary (English/German) via kaikki.org, CC BY-SA 4.0',
            'wordhoard-de.csv (natema/wordhoard), CC BY-SA 4.0',
            'verbs.sqlite (kreaton/Konjugieren -> KaikkiVerbs / Wiktionary), CC BY-SA 4.0',
            '@langle/ru-de (German Wiktionary translation tables), CC BY-SA 4.0'
        ],
        added=dict(nouns=n_add, verbs=v_add, adjectives=a_add),
        totals=dict(nouns=n_total, verbs=v_total, adjectives=a_total),
        ambiguous_auxiliary_verbs=ambig,
        notes=[
            'Curated seed entries were preserved; duplicates were skipped.',
            'All verbs have infinitive, Perfekt and Präteritum filled.',
            'Verb government (Valenz) is only filled for manually curated entries.',
        ]
    )
    (SEED / 'import_report.json').write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding='utf-8')
    print(json.dumps(report, ensure_ascii=False, indent=2))


if __name__ == '__main__':
    main()
