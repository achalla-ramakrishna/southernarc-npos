# Fare rule duplicate detection (spike)

A Spring Boot 4 service (Spring Data MongoDB, Spring MVC). A standalone spike, not part of nPOS. It answers one question: how should we stop duplicate
market fare conversion rules from getting into MongoDB, both for single CRUD writes and for
CSV/JSON uploads, and is an aggregation pipeline the right tool?

## The problem

The VA team creates rules such as "VA, SYD to MEL, economy, sold in AU on the web, from
1 Jan to 30 Jun 2026: conversion rate 1.085". The rules go to DX, which uses them to set fares.
If two ACTIVE rules cover the same market on the same day, DX has two rates for it. So:

> **Duplicate** = same market (`ruleKey`) + ACTIVE + effective periods that overlap
> (dates are inclusive; a rule that starts the day after another one ends is fine).

`ruleKey` is `carrier|origin|destination|cabin|pointOfSale|channel`, trimmed and upper-cased,
with a blank field stored as `*`. It is stored on every document so that one indexed
equality match finds the candidates. **The fields in the key are a business decision. Confirm
them with the rule owners** (for example: is `currency` or trip type part of the market?).

Findings are classified as:

| Type | Meaning |
|---|---|
| `EXACT_DUPLICATE` | An ACTIVE rule has the same market, period and rate |
| `OVERLAPPING_PERIOD` | An ACTIVE rule has the same market and an overlapping period; `rateDiffers` says whether DX would get two different rates |
| `DUPLICATE_IN_BATCH` | An earlier row in the same upload overlaps this row (the first occurrence is kept) |
| `INVALID` | Missing fields, bad airport code, rate ≤ 0, or `effectiveFrom` after `effectiveTo` |

## The answer: which approach, when

| Situation | Use | Why |
|---|---|---|
| **One row** (CRUD create/update) | One indexed `find` on `ruleKey + status + period` | About 1 ms. Its cost does not grow with the collection size. An aggregation adds nothing here. |
| **Upload, any size** (100 to 100,000 rows) | Find duplicates inside the upload in memory, then one `$in` query per 1,000 distinct markets, then compare periods in Java | The fastest at every size we measured (about 1 s for 100k rows against 132k existing rules) |
| **Duplicates already in the collection** (legacy data, writes that skipped the check) | Aggregation: `$setWindowFields` per `ruleKey` | One sorted pass over the whole collection on the server. This is where aggregation is the right tool. |
| **Concurrent writers** | Transaction + a per-market lock document, plus a partial unique index | No read-then-write check is safe on its own: two writers can both pass it |

So aggregation is not the most efficient way to check **incoming** rules. It is the right way
to **audit** what is already stored. The staging + `$lookup` aggregation was 5 to 16 times
slower than the query approach, because it writes every upload row to a staging collection
and then runs one `$lookup` sub-query per row. Its real advantages are elsewhere: existing
rules never leave the server, and the staging rows can back an "upload, review, confirm"
screen. Both strategies are in the code and return identical results.

### Measured

Local MongoDB 8.0 (single-node replica set), 132,480 ACTIVE rules, about 25% of each upload
duplicated. One warm-up, then one timed run, so read these as rough sizes, not exact figures.
Run it yourself with the `bench` profile (see below).

| Upload rows | Query + Java (ms) | Staging + aggregation (ms) | Rejected |
|---:|---:|---:|---:|
| 1,000 | 35 | 138 | 249 |
| 10,000 | 355 | 1,321 | 2,563 |
| 50,000 | 944 | 6,331 | 12,614 |
| 100,000 | 1,128 | 12,943 | 25,502 |

- Single-row check: 1.08 ms average over 2,000 checks.
- Full-collection audit (aggregation): 664 ms for 132k rules.
- The plain-driver version of this spike (before Spring) was about 25% faster
  (0.83 ms per row; 0.84 s for 100k). The difference is Spring Data mapping documents to records.
  It does not change which approach wins.

Over a real network the query approach pays to transfer the candidate rules (only six small
fields each). That cost has a limit: it can never be more than the matching part of the collection.
Re-run the benchmark against your real cluster before you settle on an approach.

## Why each piece matters

1. **A stored, normalised `ruleKey`.** Without it, " syd" and "SYD" are different markets, and
   the check needs a six-field match. `RuleKey.of` (Java) and `RuleKey.mongoExpression` (server
   backfill) must normalise in the same way.
2. **Index `{ruleKey, status, effectiveFrom, effectiveTo}`.** This index serves both the single-row
   query and the batch `$in` query. The test `candidateLookupUsesTheIndex` checks for `IXSCAN`
   and no `COLLSCAN`.
3. **A partial unique index on `{ruleKey, effectiveFrom}` for ACTIVE rules.** The database
   enforces this itself, even against writers that skip the Java check. It cannot detect
   overlaps (MongoDB has no range constraints), so it is a backstop, not the check.
4. **Check inside the upload first.** Two new rows can clash with each other, not only with
   the database. Rows are grouped by key, sorted by start date and checked in one pass.
   That is O(n log n), not every pair.
5. **Transaction + market lock for writes.** `FareRuleService` increments one small document
   per market (`fare_rule_key_locks`) inside the transaction, then checks, then inserts.
   Two writers on the same market then conflict, and one of them is retried; it then sees the
   other's rule. **Spring's `@Transactional` and `TransactionTemplate` do not retry MongoDB's
   transient write conflicts** (the driver's `withTransaction` does), so `TransactionRunner`
   retries on the `TransientTransactionError` label. In the test, 8 concurrent creates for the same market give exactly
   1 rule. **With the lock removed, all 8 got in.** Transactions need a replica set
   (Atlas always is one).
6. **Uploads: check everything first, then insert in chunks of 500.** The user gets every
   problem in one report. Each chunk re-checks against the database under the market locks,
   so a rule someone created between the check and the insert is still caught.
7. **Dates stored as UTC midnight.** Spring Data by default converts `LocalDate` using the
   JVM's time zone. On a server in Sydney, 1 Jan would be stored as 31 Dec 13:00 UTC and
   would no longer match data loaded with mongoimport. `MongoConfig` switches to the driver's
   own codecs. The tests run with the JVM set to Australia/Sydney to prove this.
8. **`conversionRate` stored as Decimal128.** Spring Data's default for `BigDecimal` is a
   string, which sorts and compares wrongly.

## Files

```
data/fare-rules-seed.json      243 rules for mongoimport (Extended JSON: dates, Decimal128).
                               Includes one INACTIVE rule and one old duplicate pair
                               (BNE-OOL) for the audit to find.
data/fare-rules-incoming.json  12 incoming rules, one per case. "_expected" says what
                               each should produce (it is ignored by the code).
data/fare-rules-incoming.csv   The same 12 rules as CSV.
data/fare-rule-single.json     One rule for the CRUD path.
src/main/java/farerules/dedup/
  RuleKey                 key definition and normalisation (Java and server expression)
  DuplicateChecker        single-row and batch check using queries   <- recommended
  AggregationChecker      batch check using staging + $lookup + $setWindowFields
  InBatchDuplicates       sorted single-pass check inside one upload
  FareRuleService         create / update / delete / import with transaction + market lock
  TransactionRunner       Spring transaction with retry on MongoDB transient errors
  DuplicateAudit          aggregation that finds duplicates already stored
  FareRuleRepository      MongoTemplate queries, indexes, ruleKey backfill
  FareRuleDocument        the stored shape (@Document record)
  IndexInitializer        on startup: backfill ruleKey, then create indexes
  MongoConfig             UTC date codecs, MongoTransactionManager
  Bench                   benchmark, runs only with the "bench" profile
  web/FareRuleController  REST API; web/BatchReader reads CSV and JSON uploads
```

## API

| Method and path | What it does |
|---|---|
| `POST /api/fare-rules` | Create one rule. 201 with `{id}`; 409 for a duplicate; 422 for an invalid rule. The body lists the findings. |
| `GET /api/fare-rules/{id}` | Read one rule |
| `PUT /api/fare-rules/{id}` | Update; the rule is not compared with itself. 204, 404, 409 or 422 |
| `DELETE /api/fare-rules/{id}` | Soft delete (status INACTIVE). The market is then free. |
| `POST /api/fare-rules/check?excludeId=` | Dry run for one rule. Always 200: `{duplicate, finding}` |
| `POST /api/fare-rules/batch/check?strategy=QUERY\|AGGREGATE` | Check an upload without writing. The body is a JSON array, or a multipart field `file` with a `.csv` or `.json` file. |
| `POST /api/fare-rules/batch/import?strategy=` | Check, then insert the accepted rows. Returns `{inserted, report}` |
| `GET /api/fare-rules/audit` | Duplicates already stored |

In a report, `rowIndex` 0 is the first data row: line 2 of a CSV file. A CSV file needs a
header row with the JSON field names (see `data/fare-rules-incoming.csv`).

## Run it

Needs Java 21+, Maven, and MongoDB 6.0+ running as a **replica set**, because transactions need
one (Atlas is always one). Docker is needed for `mvn test`, which starts MongoDB with Testcontainers.

```bash
docker run -d --name mongo -p 27017:27017 mongo:8.0 --replSet rs0
```

```bash
docker exec mongo mongosh --quiet --eval 'rs.initiate({_id:"rs0",members:[{_id:0,host:"localhost:27017"}]})'
```

```bash
mongoimport --db farerules --collection fare_rules --jsonArray --file data/fare-rules-seed.json
```

```bash
mvn package
```

```bash
java -jar target/fare-rule-dedup.jar
```

On startup the app backfills `ruleKey` and then creates the indexes, in that order (the unique
index is on `ruleKey`). Two things to know:

- If old data already has two ACTIVE rules with the same market and start date, the index
  build fails and the app stops. Start it with `--farerules.setup-on-startup=false`, call the
  audit endpoint, fix those rules, and restart.
- **Once the indexes exist, do not mongoimport more rules into the collection.** Documents
  without a `ruleKey` all have the key `null`, so the unique index rejects the third one.
  Send new rules through the import endpoint instead.

Set `MONGODB_URI` and `MONGODB_DB` to point at another server.

```bash
curl -s -X POST localhost:8080/api/fare-rules -H 'Content-Type: application/json' -d @data/fare-rule-single.json
```

```bash
curl -s -F file=@data/fare-rules-incoming.csv 'localhost:8080/api/fare-rules/batch/check?strategy=AGGREGATE'
```

```bash
curl -s -F file=@data/fare-rules-incoming.csv localhost:8080/api/fare-rules/batch/import
```

```bash
curl -s localhost:8080/api/fare-rules/audit
```

The benchmark uses its own database (`farerules_bench`), drops it before and after, and
refuses to run against any other database:

```bash
java -jar target/fare-rule-dedup.jar --spring.profiles.active=bench
```

Expected result for the incoming file: rows 3, 4, 5, 7 and 10 are accepted
(NEW-004, -005, -006, -008, -011). Every other row is rejected for the reason in its `_expected` field.
NEW-002 and NEW-003 are also reported as `DUPLICATE_IN_BATCH`, because they overlap NEW-001.
`FareRuleApiIntegrationTest` checks this for both strategies and both file formats.

## The audit pipeline in mongosh

```js
db.fare_rules.aggregate([
  { $match: { status: "ACTIVE" } },
  { $setWindowFields: {
      partitionBy: "$ruleKey",
      sortBy: { effectiveFrom: 1, _id: 1 },
      output: { earlier: {
        $top: { sortBy: { effectiveTo: -1, _id: 1 },
                output: { ruleId: "$ruleId", effectiveTo: "$effectiveTo" } },
        window: { documents: ["unbounded", -1] } } } } },
  { $match: { $expr: { $and: [ { $ne: ["$earlier", null] },
                               { $lte: ["$effectiveFrom", "$earlier.effectiveTo"] } ] } } },
  { $project: { _id: 0, ruleKey: 1, ruleId: 1, effectiveFrom: 1, effectiveTo: 1, overlaps: "$earlier" } }
], { allowDiskUse: true })
```

For each rule, `earlier` is the earlier-starting rule in the same market with the latest end
date. If this rule starts on or before that date, the two overlap.

## Not covered yet

- **Wildcards that overlap specific values.** For example, a rule for `channel = *` and
  another for `channel = WEB`. Whether that is a duplicate or an intended override is a
  business rule. If it is a duplicate, each incoming row has to be checked against its
  wildcard variants as well (a few extra keys per row in the `$in` list).
- **A repeated `ruleId` in an upload.** It is not checked before insert, so the unique
  index rejects that chunk of 500 rows. Add it to the validation if uploads can carry
  existing ids.
- **Security.** The endpoints have no authentication. In the real service they would sit
  behind Keycloak, like the rest of the platform.
- **Java 21.** The spike builds with Java 21 because that is what the build machine has.
  Spring Boot 4 runs on 17 or later, and nothing here depends on the version.
