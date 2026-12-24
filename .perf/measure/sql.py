#!/usr/bin/env python3
"""Host SQLite benchmark for the hot MusicDao queries.

Builds the latest exported Room schema in a temp dir, seeds 10,000 songs
deterministically, runs the @Query text parsed out of MusicDao.kt by method
name, and prints one JSON object of median integer microseconds as the last
stdout line.

    python .perf/measure/sql.py                      # current MusicDao.kt
    python .perf/measure/sql.py --dao old/MusicDao.kt  # e.g. from `git show HEAD:<path>`
    python .perf/measure/sql.py --dao old/MusicDao.kt --schema app/schemas/<db>/5.json  # old queries on the old schema
"""
import argparse
import glob
import hashlib
import json
import os
import random
import re
import sqlite3
import statistics
import sys
import tempfile
import time

REPO = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
DEFAULT_DAO = os.path.join(REPO, "app/src/main/java/com/yuukifst/orpheus/data/database/MusicDao.kt")
SONGS, ALBUMS, ARTISTS, DIRS, CLOUD_SONGS = 10_000, 800, 600, 500, 200
ALLOWED_DIRS = 400
SEARCH_LIMIT = 100
PAGE_SIZE = 60
RUNS = 9


# ---------- MusicDao.kt parsing ----------

STRING_TOKEN = re.compile(r'"""(.*?)"""|"((?:[^"\\]|\\.)*)"|([A-Za-z_][A-Za-z0-9_]*)|(\+)|(\s+)', re.S)


def kotlin_string_consts(src):
    consts = {}
    for m in re.finditer(r'private const val (\w+)\s*=\s*"""(.*?)"""', src, re.S):
        consts[m.group(1)] = m.group(2)
    for m in re.finditer(r'private const val (\w+)\s*=\s*"((?:[^"\\\n]|\\.)*)"\s*$', src, re.M):
        consts[m.group(1)] = m.group(2).encode().decode("unicode_escape")
    return consts


def eval_concat(expr, consts):
    """Evaluate a Kotlin concatenation of string literals and string consts."""
    out, pos = [], 0
    expr = expr.strip()
    while pos < len(expr):
        m = STRING_TOKEN.match(expr, pos)
        if not m:
            raise ValueError(f"cannot parse @Query expression near: {expr[pos:pos + 40]!r}")
        raw, plain, ident = m.group(1), m.group(2), m.group(3)
        if raw is not None:
            out.append(raw)
        elif plain is not None:
            out.append(plain.encode().decode("unicode_escape"))
        elif ident is not None:
            out.append(consts[ident])
        pos = m.end()
    return "".join(out)


def query_for(src, consts, *method_names):
    """SQL of the first method name that exists; several names cover methods split or renamed."""
    for name in method_names:
        fun = re.search(r"\bfun\s+" + re.escape(name) + r"\s*\(", src)
        if not fun:
            continue
        start = src.rfind("@Query(", 0, fun.start())
        if start < 0:
            raise ValueError(f"{name} has no @Query")
        depth, i = 0, start + len("@Query")
        while True:  # find the matching ')' while skipping string literals
            if src.startswith('"""', i):
                i = src.index('"""', i + 3) + 3
                continue
            ch = src[i]
            if ch == '"':
                i += 1
                while src[i] != '"':
                    i += 2 if src[i] == "\\" else 1
            elif ch == "(":
                depth += 1
            elif ch == ")":
                depth -= 1
                if depth == 0:
                    break
            i += 1
        return eval_concat(src[start + len("@Query("):i], consts)
    raise KeyError(f"none of {method_names} found in MusicDao")


def bind(sql, params):
    """Room-style binding: :name -> ?, list params expand, booleans become 0/1."""
    args = []

    def repl(m):
        value = params[m.group(1)]
        if isinstance(value, (list, tuple)):
            args.extend(value)
            return ",".join("?" * len(value))
        args.append(int(value) if isinstance(value, bool) else value)
        return "?"

    return re.sub(r"(?<![:\w]):(\w+)", repl, sql), args


# ---------- fixture ----------

WORDS = ["love", "night", "the", "fire", "dream", "blue", "rain", "heart", "city", "light",
         "dance", "shadow", "river", "gold", "ocean", "star", "wild", "echo", "storm", "ghost"]


def latest_schema():
    files = glob.glob(os.path.join(REPO, "app/schemas/**/*.json"), recursive=True)
    return max(files, key=lambda f: int(os.path.splitext(os.path.basename(f))[0]))


def build_db(path, schema_path=None):
    schema = json.load(open(schema_path or latest_schema(), encoding="utf-8"))["database"]
    db = sqlite3.connect(path)
    for entity in schema["entities"]:
        db.execute(entity["createSql"].replace("${TABLE_NAME}", entity["tableName"]))
        for index in entity.get("indices", []):
            sql = index["createSql"].replace("${TABLE_NAME}", entity["tableName"])
            if index["name"].endswith("_nocase"):  # OrpheusDatabase.installSongSortIndexes rebuilds these
                sql = sql.replace("`title`", "`title` COLLATE NOCASE", 1)
            db.execute(sql)
    rng = random.Random(20261224)
    db.executemany("INSERT INTO artists VALUES (?,?,?,?,?)",
                   [(i, f"Artist {i} {rng.choice(WORDS)}", 0, None, None) for i in range(1, ARTISTS + 1)])
    db.executemany("INSERT INTO albums VALUES (?,?,?,?,?,?,?,?,?)",
                   [(i, f"{rng.choice(WORDS).title()} Album {i}", f"Artist {i % ARTISTS + 1}", i % ARTISTS + 1,
                     f"content://media/external/audio/albumart/{i}", 0, 0, 2000 + i % 25, None)
                    for i in range(1, ALBUMS + 1)])
    songs, cross_refs = [], []
    ids = list(range(1, SONGS - CLOUD_SONGS + 1)) + list(range(-CLOUD_SONGS, 0))
    for song_id in ids:
        album = rng.randint(1, ALBUMS)
        artist = album % ARTISTS + 1
        title = " ".join(rng.choice(WORDS).title() for _ in range(rng.randint(1, 4)))
        directory = f"/storage/emulated/0/Music/Folder{album % DIRS:04d}"
        source_type = 5 if song_id < 0 else 0
        songs.append((song_id, title, f"Artist {artist}", artist, None, artist, f"Album {album}", album,
                      f"content://media/external/audio/media/{song_id}", f"orpheus-art://song/{song_id}",
                      180_000 + abs(song_id), rng.choice(["Rock", "Pop", "Jazz", None]),
                      f"{directory}/{abs(song_id):05d} - {title}.flac", directory, 0, None, abs(song_id) % 20, 1,
                      2000 + abs(song_id) % 25, 1_700_000_000_000 + song_id, "audio/flac", 900_000, 44_100,
                      json.dumps([{"id": artist, "name": f"Artist {artist}", "primary": True}]),
                      source_type, 0, 0, 0, 0, 0, 0))
        cross_refs.append((song_id, artist, 1))
        if song_id % 5 == 0:
            cross_refs.append((song_id, (artist + 7) % ARTISTS + 1, 0))
    db.executemany("INSERT INTO songs VALUES (" + ",".join("?" * 31) + ")", songs)
    db.executemany("INSERT OR IGNORE INTO song_artist_cross_ref VALUES (?,?,?)", cross_refs)
    db.execute("INSERT INTO songs_fts(rowid, title, artist_name) SELECT id, title, artist_name FROM songs")
    db.commit()
    return db


# ---------- measurement ----------

def median_us(db, sql, args):
    samples = []
    rows = None
    for _ in range(RUNS):
        start = time.perf_counter()
        rows = db.execute(sql, args).fetchall()
        samples.append(time.perf_counter() - start)
    return int(statistics.median(samples) * 1_000_000), rows


def hot_queries(dao_path):
    src = open(dao_path, encoding="utf-8").read()
    consts = kotlin_string_consts(src)
    q = lambda *names: query_for(src, consts, *names)
    return src, {
        "albums": q("getAlbums"),
        "artists": q("getArtistsWithSongCountsFiltered"),
        # The first name is the current DAO, the second an older one passed with --dao.
        "songs_page": q("getSongsPageByTitleAsc", "getSongsPaginated"),
        "songs_ids": q("getSongIdsByTitleAsc", "getSongIdsSorted"),
        "search_fts": q("searchSongsLimitedMatch"),
        "search_like": q("searchSongsLimitedLike"),
    }


def run(dao_path, db):
    src, queries = hot_queries(dao_path)
    dirs = [r[0] for r in db.execute("SELECT DISTINCT parent_directory_path FROM songs ORDER BY 1")][:ALLOWED_DIRS]
    results, rows_by_key = {}, {}

    def measure(key, sql, params, wrap=None):
        bound, args = bind(sql, params)
        if wrap:
            bound = wrap % bound
        results[key], rows_by_key[key] = median_us(db, bound, args)

    for label, allowed, apply in (("unfiltered", [], False), ("filtered", dirs, True)):
        common = {"allowedParentDirs": allowed, "applyDirectoryFilter": apply, "filterMode": 0}
        measure(f"albums_{label}_us", queries["albums"], {**common, "minTracks": 0})
        measure(f"artists_{label}_us", queries["artists"], common)
    page = {"allowedParentDirs": [], "applyDirectoryFilter": False, "filterMode": 0, "sortOrder": "song_title_az"}
    measure("songs_first_page_us", queries["songs_page"], page, f"SELECT * FROM ( %s ) LIMIT {PAGE_SIZE} OFFSET 0")
    measure("songs_count_us", queries["songs_page"], page, "SELECT COUNT(*) FROM ( %s )")
    measure("songs_page_3000_us", queries["songs_page"], page, f"SELECT * FROM ( %s ) LIMIT {PAGE_SIZE} OFFSET 3000")
    measure("songs_ids_us", queries["songs_ids"], page)
    filtered_page = {**page, "allowedParentDirs": dirs, "applyDirectoryFilter": True}
    measure("songs_count_filtered_us", queries["songs_page"], filtered_page, "SELECT COUNT(*) FROM ( %s )")
    measure("songs_first_page_filtered_us", queries["songs_page"], filtered_page,
            f"SELECT * FROM ( %s ) LIMIT {PAGE_SIZE} OFFSET 0")

    # searchSongsLimited combines FTS and LIKE in Kotlin; LIKE is skipped when the DAO short-circuits a full FTS page.
    skips_like = re.search(r"size\s*>=\s*limit", src) is not None
    for term_label, term in (("common", "ghost"), ("rare", "zqx")):
        base = {"allowedParentDirs": [], "applyDirectoryFilter": False, "limit": SEARCH_LIMIT}
        measure(f"search_fts_{term_label}_us", queries["search_fts"], {**base, "matchQuery": f"{term}*"})
        measure(f"search_like_{term_label}_us", queries["search_like"], {**base, "query": term})
        fts_full = len(rows_by_key[f"search_fts_{term_label}_us"]) >= SEARCH_LIMIT
        results[f"search_{term_label}_us"] = results[f"search_fts_{term_label}_us"] + (
            0 if skips_like and fts_full else results[f"search_like_{term_label}_us"])
    return results, rows_by_key


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--dao", default=DEFAULT_DAO, help="MusicDao.kt to read queries from")
    parser.add_argument("--schema", help="exported Room schema JSON to build (default: the latest in app/schemas)")
    parser.add_argument("--rows", action="store_true", help="also print a row digest per query to stderr")
    opts = parser.parse_args()
    with tempfile.TemporaryDirectory() as tmp:
        db = build_db(os.path.join(tmp, "bench.db"), opts.schema)
        try:
            results, rows = run(opts.dao, db)
        finally:
            db.close()
    if opts.rows:
        for key, value in rows.items():
            digest = hashlib.sha1(repr(value).encode()).hexdigest()[:10]
            print(f"{key} rows={len(value)} digest={digest}", file=sys.stderr)
    print(json.dumps(results, sort_keys=True))


if __name__ == "__main__":
    main()
