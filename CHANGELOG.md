# Changelog

All notable changes to this project are documented here. The format is based on
[Keep a Changelog](https://keepachangelog.com/), and the project aims to follow
[Semantic Versioning](https://semver.org/).

## Unreleased

`jsonify()` quotes text by Go's Unicode tables, whatever the JDK.

### Fixed

- **`jsonify()` escaped characters that Go writes as they are.** Whether a
  character is printable, and so written as it is rather than escaped, was
  asked of the JDK, whose Unicode tables are of another version on every JDK
  and Android release: JDK 17 has Unicode 13.0, the Go release the corpus is
  written by has 17.0. The 15,933 characters assigned in between, such as the
  emoji 🫠 (U+1FAE0) and every character of the scripts added since, came out
  as `\uXXXX` escapes where Go writes them as they are, and the text changed
  with the runtime. The table is now Go's (`GoPrint`, 741 ranges, written by
  the conformance generator), so `jsonify()` and `toString()` of a list or a
  map give the text Go gives on every JDK and Android release.

### Added

- Two golden files: `isprint.tsv` (Go's printable characters, checked against
  the table for every character of Unicode) and `quote.tsv` (texts drawn from
  every plane, with control characters, characters that are not printable and
  bytes that are not UTF-8, quoted as a value and as a map key). The rest of
  the corpus keeps to characters that every Unicode version classifies alike,
  and did not reach these.
- The generator names its Go toolchain (`toolchain go1.27.1` in
  `conformance/go.mod`), since the table is a matter of the Go release:
  `go run . -java-table ../src/main/java/com/arpabet/value/GoPrint.java`
  writes it again for another.

### Compatibility

- The canonical bytes, the lossless JSON and the rest of the golden corpus are
  untouched. Text escaped before is still JSON for the same characters; it is
  now written as Go writes it.
- Checked against the corpus Go v1.7.1 writes, which is the one v1.6.2 wrote:
  v1.7.1 caches what it parses of struct tags, which `ValueCodec` and
  `StructCodec` already did.

## v0.2.0 — 2026-11-24

`jsonify()` writes JSON for every value, following
[`go.arpabet.com/value`](https://github.com/arpabet/value) v1.6.2, whose
`Jsonify` it mirrors.

### Fixed

- **`jsonify()` of text quoted it as a Go string literal**, as the Go
  implementation did, which is JSON for most text and not for all of it: a
  control character came out as `\a`, `\v` or `\x1b`, a byte that is not UTF-8
  as `\xff`, and a character beyond the basic plane that is not printable with
  Go's eight-digit escape. No JSON reader takes those, so a value-rpc frame in
  the JSON wire codec that carried one was refused by the peer. A control
  character is written with JSON's four-digit escape, a character beyond the
  basic plane that is not printable as its surrogate pair, and a byte that is
  not UTF-8, which has no JSON form, as U+FFFD. Text that was rendered as JSON
  before is rendered as it was, character for character.
- **A map key was written between quotes with no escape at all**, so a key with
  a quote, a backslash or a control character in it gave text that is not
  JSON. A key is quoted as text is.
- **A double that is infinite** was written `+Inf` or `-Inf` by `jsonify()`. It
  is `null`, as NaN already was. `toString()` is unchanged.

### Compatibility

- The canonical bytes, the lossless JSON (`toJson`, `parseJson`) and
  `toString()` of anything but a list or a map are untouched. `toString()` of a
  list or a map is its `jsonify()`, and changes with it.
- The golden corpus is the one v1.6.2 of the Go implementation writes.

## v0.1.0 — 2026-11-19

The first version: the Java implementation of
[`go.arpabet.com/value`](https://github.com/arpabet/value) v1.6.1, binary
compatible with it.

### Added

- **The value model**: `Value` and its kinds (`NullValue`, `BoolValue`,
  `NumberValue`, `StringValue`, `TimestampValue`, `ListValue`, `MapValue`,
  `ExtensionValue`), immutable, with equality by canonical bytes.
- **Mutable lists and maps** (Go's mutable collections):
  `Value.mutableList`, `Value.mutableSparseList`, `Value.mutableMap`,
  `toMutable`, `toImmutable`, `isMutable`, and `update` / `updateAt` (Go's
  `Update`). They are ordinary mutable objects: the methods that return
  another collection change a mutable one and return it, and it holds what it
  is given as it is. An immutable list or map takes an immutable copy of a
  mutable one, and nothing read from bytes or text is mutable.
- **Sealing**: `Value.seal`, `Value.unseal` and `Sealer` (Go's `Seal` and
  `Unseal`): NaCl box, that is X25519, XSalsa20 and Poly1305, in pure Java
  with no dependency, interoperable with the Go implementation in both
  directions. `Sealer` makes keys, does the key agreement once per peer, and
  seals bytes that are not a value in the same form.
- **Canonical MessagePack**: `Value.pack`, `Value.unpack`, `Value.read`,
  `Value.writeTo`, `Unpacker`, and the decoding `Limits` of the Go
  implementation. The decoder reads every MessagePack form.
- **A deeper value takes no more of the thread's stack**: decoding, packing,
  JSON in both directions, printing, comparing and hashing do not recurse
  with the depth of a value past its first levels, so the thousand levels a
  decoder accepts by default take under 16 KB of stack, as a few dozen do.
- **Lossless JSON**: `Value.toJson` in the canonical and relaxed modes and
  `Value.parseJson`; `toString` and `jsonify` render as Go's `String()` and
  `Jsonify` do.
- **`ValueCodec`**: Java objects to and from values by `@Name`, `@OmitEmpty`,
  `@Sign` and `@Unsigned` (Go's `Marshal`, `Unmarshal`, `SignBytes` and
  `SignHash`), with lossless and missing-field modes, records, and converters
  for other types. `ValueCodec.named` names fields by the annotation of
  another library, as Go's `JSONValueCodec` and `MsgpackValueCodec` do by
  `json` and `msgpack` tags.
- **`Value.setLegacyBigNumbers`** (Go's `LegacyBigNumbers`, a switch for the
  process as there), `Value.unpackLegacyBigInt` and
  `Value.unpackLegacyDecimal`: reading big integers and decimals in the
  layouts the Go implementation wrote before its v1.5.0, for migrating stored
  bytes.
- **The package variables of the Go implementation** as settings of the
  process: `Value.setBase64Prefix`, `Value.setUnknownPrefix`,
  `Value.setDecimalExpDelim`, `Value.setPrecisionLevel` and
  `Value.setFirstIndexKey` (Go's `Base64Prefix`, `UnknownPrefix`,
  `DecimalExpDelim`, `PrecisionLevel` and `FirstIndexKey`).
- **`StructCodec`**: the numeric schema of `@Tag` and `@Repeated` (Go's
  `PackStruct` and `UnpackStruct`).
- **Conformance**: the vectors of the format, a golden corpus written by the
  Go implementation (sealing by `golang.org/x/crypto` included), and the
  generator that writes it (`conformance/`).
- Java 17 bytecode with no dependencies; Android API 24 and up, checked by the
  build, with R8 rules in the jar.
- **Release to Maven Central** by a workflow (`release.yaml`): signed,
  reproducible jars, uploaded to the Central Portal on a version tag.
