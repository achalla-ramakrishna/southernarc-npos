# Fare rule duplicate detection (spike)

A standalone spike, not part of nPOS. It answers one question: how should we stop duplicate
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
| **One row** (CRUD create/update) | One indexed `find` on `ruleKey + status + period` | About 0.8 ms. Its cost does not grow with the collection size. An aggregation adds nothing here. |
| **Upload, any size** (100 to 100,000 rows) | Find duplicates inside the upload in memory, then one `$in` query per 1,000 distinct markets, then compare periods in Java | The fastest at every size we measured (0.8 s for 100k rows against 132k existing rules) |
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
duplicated. One warm-up, then one timed run, so read these as rough sizes, not exact figures:

| Upload rows | Query + Java (ms) | Staging + aggregation (ms) | Rejected |
|---:|---:|---:|---:|
| 100 | 7 | 29 | 20 |
| 1,000 | 33 | 150 | 249 |
| 10,000 | 297 | 1,416 | 2,563 |
| 50,000 | 599 | 7,089 | 12,614 |
| 100,000 | 836 | 13,735 | 25,502 |

- Single-row check: 0.83 ms average over 2,000 checks.
- Full-collection audit (aggregation): 862 ms for 132k rules.

Over a real network the query approach pays to transfer the candidate rules (only six small
fields each). That cost has a limit: it can never be more than the matching part of the collection.
Re-run `bench` against your real cluster before you settle on an approach.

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
   Two writers on the same market then conflict, and MongoDB retries one of them, which then
   sees the other's rule. In the test, 8 concurrent creates for the same market give exactly
   1 rule. **With the lock removed, all 8 got in.** Transactions need a replica set
   (Atlas always is one).
6. **Uploads: check everything first, then insert in chunks of 500.** The user gets every
   problem in one report. Each chunk re-checks against the database under the market locks,
   so a rule someone created between the check and the insert is still caught.

## Files

```
data/fare-rules-seed.json      243 rules for mongoimport (Extended JSON: dates, Decimal128).
                               Includes one INACTIVE rule and one old duplicate pair
                               (BNE-OOL) for the audit to find.
data/fare-rules-incoming.json  12 incoming rules, one per case. "_expected" says what
                               each should produce (it is ignored by the code).
data/fare-rule-single.json     One rule for the CRUD path.
src/main/java/farerules/dedup/
  RuleKey                 key definition and normalisation (Java and server expression)
  DuplicateChecker        single-row and batch check using queries   <- recommended
  AggregationChecker      batch check using staging + $lookup + $setWindowFields
  InBatchDuplicates       sorted single-pass check inside one upload
  FareRuleService         create / update / importBatch with transaction + market lock
  DuplicateAudit          aggregation that finds duplicates already stored
  FareRuleRepository      indexes, backfill, queries, mapping
  Main, Bench             command line and benchmark
```

## Run it

Needs Java 21+, Maven, and MongoDB 6.0+ running as a replica set.
`$setWindowFields` with `$top` needs 5.2+; transactions need a replica set.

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
java -jar target/fare-rule-dedup.jar setup
```

`setup` backfills `ruleKey` and then creates the indexes, in that order (the unique index is
on `ruleKey`). If old data already has two ACTIVE rules with the same market and start date,
the index build fails. Run `audit`, fix those rules, and run `setup` again.

```bash
java -jar target/fare-rule-dedup.jar check-batch data/fare-rules-incoming.json
```

```bash
java -jar target/fare-rule-dedup.jar check-batch data/fare-rules-incoming.json --strategy aggregate
```

```bash
java -jar target/fare-rule-dedup.jar check-one data/fare-rule-single.json
```

```bash
java -jar target/fare-rule-dedup.jar audit
```

```bash
java -jar target/fare-rule-dedup.jar import data/fare-rules-incoming.json
```

```bash
java -jar target/fare-rule-dedup.jar bench
```

Set `MONGODB_URI` and `MONGODB_DB` to point at another server. `bench` uses its own database
(`farerules_bench`) and drops it afterwards. `mvn test` runs the unit tests, and also the
integration tests when MongoDB is reachable.

Expected result for `fare-rules-incoming.json`: rows 3, 4, 5, 7 and 10 are accepted
(NEW-004, -005, -006, -008, -011). Every other row is rejected for the reason in its `_expected` field.
NEW-002 and NEW-003 are also reported as `DUPLICATE_IN_BATCH`, because they overlap NEW-001.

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
- **CSV parsing.** The checker takes `List<FareRule>`, so a CSV reader only has to map
  columns to that record.
- **Java 21.** The spike targets Java 21 because that is what the build machine has. Nothing in it depends
  on that version.
