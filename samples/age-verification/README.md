# Sample: age verification

> 🇫🇷 [Lire en français](README.fr.md)

A Spring Boot API that accepts a zero-knowledge proof that a user is at least 18,
without ever receiving their birth year.

> **Demo only.** The circuit trusts the birth year typed by the prover. A production
> circuit must also check a signature from a trusted issuer over that data.

## What the server checks

The client sends **only the proof**. The server sets the public inputs itself:
`current_year` (from a UTC clock) and `min_age = 18`. A proof made for another year or a
lower age is therefore rejected. Backend errors return a generic `503` message; details stay in
the server logs. When too many verifications run at once, the API answers `503` with a
`Retry-After` header.

## Prerequisites

- Java 17+
- Barretenberg **bb 6.0.0** on the `PATH`, and [Noir](https://noir-lang.org/docs/getting_started/quick_start)
  **nargo 1.0.0** to produce proofs. Both run on Linux, macOS and WSL; `bb` 6 needs glibc 2.39
  (Ubuntu 24.04 or later).

## 1. Verification key

The circuit's verification key is included in
`src/main/resources/circuits/age-over-18/vk`, generated with nargo 1.0.0 and bb 6.0.0. CI
checks that it matches the circuit.

If you change the circuit or use another `bb` version, regenerate it:

```bash
cd samples/age-verification/circuits/age_over_18
nargo test
nargo compile
bb write_vk --scheme ultra_honk -b target/age_over_18.json -o target
cp target/vk ../../src/main/resources/circuits/age-over-18/vk
```

## 2. Run the API

From `samples/age-verification`:

```bash
../../mvnw spring-boot:run
```

## 3. Produce a proof (prover side) and verify it

In a real application the proof is produced on the user's device, for example with NoirJS.
For a local test, first set `current_year` in `Prover.toml` to the current year (UTC), then:

```bash
cd circuits/age_over_18
nargo compile
nargo execute
bb prove --scheme ultra_honk -b target/age_over_18.json -w target/age_over_18.gz -k ../../src/main/resources/circuits/age-over-18/vk -o target

PROOF=$(base64 -w0 target/proof)

curl -s localhost:8080/api/age/verify \
  -H 'Content-Type: application/json' \
  -d "{\"proof\":\"$PROOF\"}"
```

Expected response:

```json
{"verified":true,"verificationMillis":42}
```

`bb` command-line flags change between Barretenberg releases: check `bb --help` for the
version you installed.
