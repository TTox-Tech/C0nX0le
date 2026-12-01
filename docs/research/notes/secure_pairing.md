# Secure Pairing and Authenticated UDP Transport for a Phone-to-PC Game Controller

> **About the sources.** This session's network blocked direct fetches of rfc-editor.org, datatracker.ietf.org, csrc.nist.gov and noiseprotocol.org. Each one returned a DNS/proxy refusal.
> - **Fetched and read in full:** the Noise Protocol Framework spec (from its GitHub source, `noiseprotocol/noise_spec/noise.md`) and the wireguard-go source (`device/noise-protocol.go`, `device/constants.go`, `replay/replay.go`). Line-level quotes below come from these files.
> - **Verified only through search-result excerpts:** RFC 9382, RFC 4303/6479, RFC 9147, NIST SP 800-107/800-63B, the CPace draft and hashcat benchmarks. I could not read their full text. Claims that rest on my knowledge of the RFC text, and that the excerpts did not confirm, are marked *(spec text not re-verified this session)*.
> - **Measured locally:** brute-force and KDF timings, using Python 3 and OpenSSL-backed `hashlib` on a 4-core x86_64 cloud VM.

## Q1. How expensive is an offline brute force of a 6-digit PIN once a MAC or hash is observed, and why do slow KDFs only partly help?

### Takeaway
A 6-digit PIN carries only log2(10^6) ≈ 19.9 bits of entropy.
- **Current scheme:** key = SHA-256(prefix‖PIN) and an 8-byte HMAC on every frame. One captured 40-byte frame lets an attacker recover the PIN offline. Pure Python on one core searches the whole PIN space in about 2.5 s; a GPU does it in well under a millisecond.
- **Slow KDFs:** they multiply the attacker's cost by the work factor, but the honest device pays the same factor. On a GPU the result is still minutes, not years. Only a PAKE or a high-entropy out-of-band key removes the offline attack.

### Cited Findings
- **Measured locally (no external source).** I reimplemented the current design: key = SHA-256(b"<prefix>" + PIN), tag = HMAC-SHA256(key, 32-byte payload)[:8].
  - Exhaustive search over `%06d` found PIN 482910 after 482,911 tries in 1.20 s, about 403,000 guesses/s on one CPU core in pure Python. The full 10^6 space takes about 2.5 s.
  - One frame identifies the PIN uniquely: the chance of a false match is 10^6 × 2^-64 ≈ 5×10^-14.
- **Hashcat mode 1400 (SHA2-256) on one RTX 4090:**
  - About 22.1 GH/s with hashcat v7.0.0 — [hashcat forum, ASUS TUF RTX 4090](https://hashcat.net/forum/post-63595.html)
  - About 20.4–20.6 GH/s per card with v6.2.6 on a 14×4090 rig — [GitHub gist benchmark](https://gist.github.com/ZephrFish/b849331aafa015ddd7786ca20ce718d7)
  - Broader 4090 cracking-speed coverage — [Tom's Hardware](https://www.tomshardware.com/news/rtx-4090-password-cracking-comparison)
- **Measured locally:** `hashlib.pbkdf2_hmac("sha256", pin, salt, 600000)` took 0.125 s on one core, and `hashlib.scrypt(n=2^15, r=8, p=1)` took 0.095 s. Both are in the Python stdlib.
- **RFC 9382 (SPAKE2)** defines a memory-hard function (MHF) step for the password, citing scrypt as an example. It leaves parameter selection out of scope — [RFC 9382](https://www.rfc-editor.org/rfc/rfc9382.html), via search excerpt.
  - An earlier draft said the hash "SHOULD be a MHF so as to slow down brute-force attackers" — [draft-irtf-cfrg-spake2-25](https://www.ietf.org/archive/id/draft-irtf-cfrg-spake2-25.html)
- **NIST SP 800-63B-4** (final, July 2025) supersedes 800-63B. It treats short numeric secrets as acceptable only when attempts are rate-limited by the verifier.
  - A secondary summary says it caps consecutive failures at no more than 100 before disabling the authenticator — [NIST SP 800-63B-4 authenticators](https://pages.nist.gov/800-63-4/sp800-63b/authenticators); summary at [oneuptime blog](https://oneuptime.com/blog/post/2026-08-29-how-to-rate-limit-mfa-code-attempts-without-creating-an-account-lockout-dos/view). The exact final wording was not verified.
  - Activation secrets have a recommended minimum of 6 digits — [Kaspersky summary](https://www.kaspersky.com/blog/2024-password-and-otp-requirements-nist-sp-800-63/52544/)
  - The point is that NIST relies on *online* throttling, which an attacker holding a MAC transcript simply bypasses.

### Inferences
- **GPU cost with no KDF.** Each PIN guess costs about 3–5 SHA-256 compressions: one for the key and about four for HMAC. That is roughly 4–5 million compressions for the whole space, which is under 1 ms on a 4090 at about 22 GH/s. Even a phone or laptop CPU finishes in seconds, as the measurement shows. The PIN is effectively public to anyone who sniffs one frame.
- **GPU cost with PBKDF2-SHA256 at 600k iterations.** PBKDF2 costs about 2 compressions per iteration. 10^6 × 600,000 × 2 ≈ 1.2×10^12 compressions, or about 55 s on one 4090 at about 22 GH/s; this is a back-of-envelope figure, and real hashcat PBKDF2 throughput is lower than raw SHA-256.
  - On CPU, at the measured 0.125 s per guess per core, it is about 35 core-hours: about 9 h on a 4-core laptop.
  - The phone pays roughly 0.1–0.5 s per connect for this.
  - Conclusion: a KDF stretches about 20 bits of entropy to an effective "20 + log2(work)" ≈ 39 bits. That is still crackable by a motivated LAN-party attacker within the lifetime of a long-lived key.
- **Memory-hard functions (scrypt/Argon2)** narrow the GPU advantage but do not change the 10^6-candidate ceiling. Argon2 is not in the Python stdlib or the Android JDK, so it would need a dependency. scrypt is in Python `hashlib` but not in the Android JDK, so Kotlin would need BouncyCastle or a hand port.
- **The hardcoded default PIN 482910** is a public constant. Anyone who decompiles the APK or reads the repo has the key, so no brute force is needed at all.
- **The same analysis holds for any PIN-only design**, even with per-session nonces. A challenge/response or HMAC handshake built from a PIN still gives a passive observer a verifiable transcript. Only a PAKE (Q2) or a high-entropy key (QR/OOB) fixes this.

### Gaps
- I could not retrieve an exact hashcat RTX 4090 figure for PBKDF2-HMAC-SHA256 (mode 10900) or scrypt (mode 8900): the gist host was blocked. The GPU PBKDF2 estimate above is derived, not measured.
- I did not measure PBKDF2/scrypt latency on a real Android device. Estimate a 2–5× slowdown from desktop and check it on hardware.

## Q2. Which PAKE protocols fit (SPAKE2, CPace), how do they stop offline attacks, what libraries exist, and is QR-code pairing simpler?

### Takeaway
- **What a PAKE buys you.** SPAKE2 and CPace turn a 6-digit code into a strong session key. A passive eavesdropper learns nothing testable. An active attacker gets one guess per protocol run, so with a few retries before the code is regenerated the odds are about 1 in 10^5–10^6.
- **The catch for this stack.** Both need elliptic-curve point arithmetic, which neither the Android JDK APIs at minSdk 28 nor the Python stdlib provide. A PAKE therefore always costs a dependency: BouncyCastle or a vendored implementation on Android, and `spake2` or `cryptography` in Python.
- **The stdlib-only alternative.** Show a QR code on the PC containing a fresh 256-bit random key plus host/port. The phone scans it and stores the key; transport keys are then derived per session.
- **Precedent.** Android's own `adb pair` uses BoringSSL SPAKE2 with a 6-digit code.

### Cited Findings
- **SPAKE2 standard.** SPAKE2 is published as RFC 9382 (Informational, Sept 2023); SPAKE2+ (augmented) is RFC 9383 — [RFC 9382](https://www.rfc-editor.org/rfc/rfc9382.html), [RFC 9383](https://rfc-editor.org/rfc/rfc9383). SPAKE2 was "not selected in the CFRG PAKE competition", but was published because of existing use, for example in Kerberos — [RFC 9382 via search](https://datatracker.ietf.org/doc/html/rfc9382).
- **SPAKE2 protocol mechanics** *(spec text not re-verified this session)* — [RFC 9382 §3–4](https://www.rfc-editor.org/rfc/rfc9382.html):
  - Message A sends pA = w·M + X with X = x·P; message B sends pB = w·N + Y. Here w is derived from the password via the MHF, and M, N are fixed points with unknown discrete log.
  - Both sides compute K = h·x·(pB − w·N) = h·y·(pA − w·M).
  - The transcript TT is the length-prefixed concatenation of A, B, pA, pB, K and w. Hash(TT) is split into Ke (the session key) and Ka. Ka is expanded to the confirmation keys KcA and KcB, and each side sends a MAC over TT.
  - Security property: a passive attacker cannot test guesses, and an active attacker can test only one password guess per run.
- **CPace.** It is an IRTF CFRG research-group draft (`draft-irtf-cfrg-cpace`). It lets two parties sharing a low-entropy password derive a strong key, and works with prime- and non-prime-order groups. Authors: Abdalla, Haase, Hesse. The latest version found is -21 (April 2026), "In IESG Review", intended Informational — [datatracker draft-irtf-cfrg-cpace](https://datatracker.ietf.org/doc/draft-irtf-cfrg-cpace/). (CPace is widely reported as the CFRG's balanced-PAKE recommendation from its 2019–2020 selection; the search results did not confirm the wording of that decision.)
- **Android `adb pair` uses SPAKE2:**
  - AOSP `pairing_auth.cpp` builds a BoringSSL SPAKE2 context with role names "adb pair client" and "adb pair server", generates a message from the password bytes, and derives a cipher from the peer's message — [AOSP pairing_auth.cpp](https://android.googlesource.com/platform/packages/modules/adb/+/a9b3987d/pairing_auth/pairing_auth.cpp); see also [pairing_connection.cpp](https://android.googlesource.com/platform/packages/modules/adb/+/9a5ee7d5/pairing_connection/pairing_connection.cpp)
  - A Java reimplementation says the password material is the pairing code bytes combined with TLS exporter bytes. This binds the PAKE to the outer TLS channel — [spake2-java](https://github.com/flyfish233/spake2-java)
  - BoringSSL's SPAKE2 is not wire-compatible with RFC 9382 — [hex.pm spake2 package files](https://hex.pm/packages/spake2/0.1.0/files)
  - Codes are 6 digits and expire after about 60 s. This comes from a non-authoritative third-party guide — [mintlify adb wireless guide](https://www.mintlify.com/KilzaNiko/apk-extractor-adb/api/wireless)
- **Python library.** `spake2` (Brian Warner) is a SPAKE2 implementation with an Ed25519-group default and 33-byte messages. Current releases depend on `cryptography` for HKDF; v0.9 is MIT-licensed — [PyPI spake2](https://pypi.org/project/spake2/0.7), [Arch package python-spake2 0.9](https://www.archlinux.org/packages/extra/any/python-spake2), [FreshPorts py-spake2](https://freshports.org/security/py-spake2/). A Rust crate is compatible with the Python implementation — [docs.rs spake2](https://docs.rs/crate/spake2/latest).
- **Android curve APIs:**
  - `KeyAgreement` lists XDH (X25519) only from API 33, with ECDH available much earlier — [Android KeyAgreement reference](https://developer.android.com/reference/javax/crypto/KeyAgreement)
  - Conscrypt's Android 14 module notes mention "limited support for X25519" — [source.android.com Conscrypt module](https://source.android.com/docs/core/ota/modular-system/conscrypt?hl=en)
- **Noise on PSK entropy.** Noise fixes PSKs at 256 bits partly "to deter users from mistakenly using low-entropy passwords as pre-shared keys", and requires that "Pre-shared symmetric keys must be secret values with 256 bits of entropy" — [Noise spec §15.1, §14 (GitHub source)](https://raw.githubusercontent.com/noiseprotocol/noise_spec/master/noise.md). A PIN-derived PSK in Noise therefore inherits the Q1 offline attack.

### Inferences
- **Library availability at minSdk 28 (Kotlin):**
  - The JDK/Android APIs offer EC key agreement only as an opaque operation: ECDH on P-256, and XDH from API 33. They do not expose point addition or scalar multiplication on arbitrary points, which SPAKE2 (w·M + X) and CPace (hash-to-curve generator) both need.
  - Conscrypt bundles BoringSSL, which contains SPAKE2, but I found no public Java API for it. Options are BouncyCastle (`org.bouncycastle` math.ec on P-256 or Curve25519), a small vendored Kotlin implementation (risky), or a JNI build of BoringSSL `SPAKE2_*`. All are dependencies.
- **Python.** The stdlib has no elliptic-curve arithmetic, so SPAKE2 needs `pip install spake2` (which pulls in `cryptography`). Pure-Python CPace exists only in reference code.
- **Recommended pairing UX: QR-first, PIN as optional fallback.**
  - The PC bridge generates `k_pair = secrets.token_bytes(32)` and displays a QR code with `ctrl://<ip>:<port>?id=<pc_id>&k=<base64url(k_pair)>&v=1`.
  - The phone scans it and stores `k_pair` in Android Keystore-wrapped storage (EncryptedSharedPreferences or a Keystore AES key).
  - This needs only `secrets`/`hmac`/`hashlib` on the PC. Caveats: Python has no stdlib QR encoder (needs `qrcode`/`segno`, or render the key as about 52 base32 characters for manual entry), and the Android QR decoder needs ZXing or ML Kit.
  - The QR is the out-of-band channel. An attacker must see the screen to steal it, which matches the Chromecast/WhatsApp-Web style of "look at the screen" pairing.
- **If keeping a typed 6-digit code,** use it only inside a PAKE (SPAKE2 or CPace) and add these rules:
  - Generate a fresh random code per pairing session; never hardcode it.
  - Expire it after about 60 s, like adb.
  - Allow at most about 3–5 failed attempts, then regenerate.
  - The pairing then gives an attacker a success probability of about 5×10^-6 per pairing window.
  - The PAKE output should then be used to transfer or derive a long-term 256-bit pairing key, so the PIN is never reused.

### Gaps
- I could not fetch the full RFC 9382 text to quote section numbers, or confirm the exact current MHF wording; the search summary suggests it may have been softened from the draft's "SHOULD".
- I did not confirm whether Conscrypt exposes any SPAKE2 entry point. I found none.
- I did not verify the exact adb password composition (code ‖ TLS exporter) from the primary AOSP source, only from a third-party reimplementation.

## Q3. Is a truncated HMAC (8-byte tag) secure enough?

### Takeaway
A 64-bit HMAC-SHA256 tag gives a per-attempt forgery probability of about 2^-64. Even at line-rate flooding of about 1.5M packets/s, the expected time to one forgery is about 390,000 years, so 8 bytes is acceptable for real-time input. The current weakness is the low-entropy key, not the tag length. Going to 12–16 bytes costs only 4–8 extra bytes per packet and matches IPsec, SSH and Noise practice.

### Cited Findings
- **SP 800-107r1 (secondary account).** HMAC truncation has a minimum MacTag length of 32 bits (§5.3.3), and §5.3.5 discourages tags shorter than 64 bits — [arXiv 2604.00151 citing SP 800-107r1](https://arxiv.org/pdf/2604.00151). The same source gives the idealized bound Pr[forge] < min(1, 2^(t−λ)) for 2^t verification attempts on a λ-bit tag.
  - It also reports that NIST announced in Dec 2022 plans to withdraw SP 800-107r1, and that the 2024 draft of SP 800-224 carries the truncated-HMAC guidance — [arXiv 2604.00151](https://arxiv.org/pdf/2604.00151)
  - I could not open the NIST text directly — [csrc.nist.gov glossary MacTagLen](https://csrc.nist.gov/glossary/term/mactaglen)
- **Noise uses fixed 128-bit tags** because "Some algorithms (e.g. GCM) lose more security than an ideal MAC when truncated" and because Noise "may be used … where attackers can receive rapid feedback on whether guesses for authentication data are correct" — [Noise spec §15.1](https://raw.githubusercontent.com/noiseprotocol/noise_spec/master/noise.md)
- **Short GCM tags degrade** below the ideal 2^-λ. NIST plans to remove GCM tags under 96 bits — [Ferguson comment on GCM, NIST](https://csrc.nist.gov/CSRC/media/projects/Block-Cipher-Techniques/documents/BCM/comments/CWC-GCM/Ferguson2.pdf), [draft-mattsson-cfrg-aes-gcm-sst](https://www.ietf.org/archive/id/draft-mattsson-cfrg-aes-gcm-sst-08.html). This applies to GCM, not HMAC.
- **RFC 2104 §5** *(spec text not re-verified this session)* recommends that the output length t of a truncated HMAC be not less than half the hash output and not less than 80 bits. For SHA-256 that suggests ≥128 bits by that rule of thumb — [RFC 2104](https://www.rfc-editor.org/rfc/rfc2104). IPsec's HMAC-SHA-256-128 truncates to 128 bits — [RFC 4868](https://www.rfc-editor.org/rfc/rfc4868).

### Inferences
- **Flooding math.** A 40-byte UDP payload on Ethernet is about 82–84 bytes on the wire, so 1 Gbit/s ≈ 1.5M packets/s. 2^64 / 1.5×10^6 / 3.15×10^7 s/yr ≈ 3.9×10^5 years per expected forgery. Wi-Fi rates are lower still. Every forged attempt is also bounded by the replay window and by per-session keys.
- **8 bytes meets SP 800-107's "≥64 bits" comfort level** (secondary source) but sits below RFC 2104's half-hash heuristic.
- **Recommendation.** If the frame budget allows, use 16-byte tags, which costs nothing measurable in latency. Otherwise keep 8 bytes, but only with:
  1. a high-entropy session key;
  2. a strict replay window;
  3. dropping and rate-limiting failed packets per source;
  4. never revealing *why* a packet failed (no feedback oracle).
- **Do not truncate GCM tags** if moving to AEAD; keep 16.

### Gaps
- The verbatim SP 800-107r1 §5.3.x text and the SP 800-224 draft status were not verified; csrc.nist.gov was blocked.

## Q4. How should replay protection work over UDP, and why is "accept large backward jumps" unsafe?

### Takeaway
- **Recommended design:** derive fresh per-session, per-direction keys from a handshake with random nonces from both sides. Send an explicit 64-bit counter per packet. Accept a packet only if its MAC verifies and its counter is new within a sliding bitmap window (64–2048 packets), as in IPsec/DTLS/WireGuard.
- **Reconnects** must run a new handshake, which yields new keys and a counter reset to 0. Never accept a counter rollback under the same key.
- **The current rule is a replay oracle.** It accepts any sequence number at least 50 below the last one, under a static PIN-derived key. An attacker can record old frames, or frames from yesterday's session, and replay them whenever the live counter is more than 50 ahead.

### Cited Findings
- **IPsec windows.** RFC 4302/4303 define minimum anti-replay window sizes of 32 and 64, with no requirement beyond 64 — [RFC 6479](https://www.rfc-editor.org/rfc/rfc6479)
- **How the window works.** It tracks sequence numbers "received and authenticated", and slides when a higher validated number arrives — [RFC 6479](https://datatracker.ietf.org/doc/html/rfc6479); [RFC 4303](https://datatracker.ietf.org/doc/html/rfc4303)
- **Window sizes in practice** are typically 32 and 64, with some devices supporting up to 1024 — [USPTO patent 8396985](https://image-ppubs.uspto.gov/dirsearch-public/print/downloadPdf/8396985)
- **RFC 4303 §3.4.3** *(spec text not re-verified this session)*:
  - The receiver first checks the sequence number against the window, which is a cheap early drop.
  - It then verifies the ICV.
  - It updates the window only after the ICV verifies, so forged packets cannot advance or poison the window.
  - The 64-bit (ESN) or 32-bit counter must never cycle; the SA must be rekeyed first — [RFC 4303](https://datatracker.ietf.org/doc/html/rfc4303)
- **DTLS** "optionally supports record replay detection … the same as in IPsec AH/ESP, by maintaining a bitmap window of received records". Records too old for the window, or seen before, are silently discarded. DTLS 1.3 keeps a 2^48−1 sequence limit in practice — [RFC 9147](https://www.rfc-editor.org/rfc/rfc9147.html)
- **Noise §11.4 on UDP:** "an application protocol can send the `n` value used for encrypting each transport message alongside that message … Recipients doing this must track the received `n` values for which decryption was successful and reject any message which repeats such a value, to prevent replay attacks." Also from Noise: "Nonces are not allowed to wrap back to zero", and rekey "doesn't reset the cipherstate's `n` value", so a new handshake is needed for counter resets — [Noise spec §11.3–11.4, §14](https://raw.githubusercontent.com/noiseprotocol/noise_spec/master/noise.md)
- **WireGuard's replay filter** implements RFC 6479 with `ringBlocks = 1<<7` blocks of 64 bits, so `windowSize = (128-1)*64 = 8128`. It rejects counters `>= limit` and counters more than `windowSize` behind `last`. It moves the window forward only on newer counters — [wireguard-go replay/replay.go](https://raw.githubusercontent.com/WireGuard/wireguard-go/master/replay/replay.go)
  - WireGuard rekeys after 120 s (`RekeyAfterTime`) or 2^60 messages. It rejects keys after 180 s (`RejectAfterTime`) or `2^64 − 2^13 − 1` messages — [wireguard-go device/constants.go](https://raw.githubusercontent.com/WireGuard/wireguard-go/master/device/constants.go)

### Inferences
- **Why the "≥50 below" reset rule is unsafe:**
  1. **Unbounded replay.** Any captured frame with seq s is accepted again whenever last − s ≥ 50. Because the key never changes (fixed PIN, fixed prefix), frames captured days earlier are valid forever. An attacker can replay "button held" frames or rumble/PING frames at will.
  2. **Desync.** After a replayed low seq is accepted, `last` drops. The attacker can then replay the whole recorded sequence, or block the real phone's next packets, depending on implementation.
  3. **Possible reflection.** If PC→phone and phone→PC packets share the same key and format, a captured packet can be bounced to the other side.
- **Fix:**
  - **(a) Handshake per connection:** client sends `HELLO(client_nonce16, pc_id)`; PC replies `HELLO_ACK(server_nonce16, MAC)`. Both derive keys with HKDF-SHA256 (RFC 5869):
    - `prk = HMAC(k_pair, cn‖sn)`
    - `k_c2s = HKDF-Expand(prk, "c2s v1", 32)`
    - `k_s2c = HKDF-Expand(prk, "s2c v1", 32)`
    - HKDF is about 10 lines on top of `hmac`/`hashlib` and Android `Mac`, with no dependency. Both sides confirm with MACs over the transcript before any input is accepted.
  - **(b) Packet format:** `[1-byte type][8-byte counter][payload][tag]`, with the MAC covering type, counter and payload under the direction-specific key.
  - **(c) Receive side:** a 64- or 128-bit bitmap window. Check the window, then the MAC, then update. For a 60–250 Hz controller stream, a 64-packet window covers 0.25–1 s of reordering, which is plenty.
  - **(d) Reconnect** means a new handshake. A stale session's packets fail the MAC under the new keys.
  - **(e) Rotation:** rekey every N minutes or 2^32 packets, either by re-handshake or by `k' = HKDF(k, "rekey")`.
  - **(f) Input semantics:** send absolute state (full button and axis snapshot) per frame rather than deltas. Out-of-window losses then do no harm.

### Gaps
- The verbatim RFC 4303 §3.4.3 and Appendix A text was not retrieved; rfc-editor.org was blocked.

## Q5. Should we use DTLS 1.3, Noise or a WireGuard-like design instead of a custom protocol?

### Takeaway
Under the stdlib-only constraint, a full DTLS 1.3 or Noise stack is impractical.
- **Dependency gaps:** Python's `ssl` has no DTLS; neither X25519 nor ChaCha20-Poly1305 nor AES-GCM is in the Python stdlib; X25519 on Android needs API 33.
- **Best fit for those constraints:** a minimal "WireGuard-lite" design: a QR-delivered 256-bit PSK, a nonce-exchange handshake with HKDF to per-session, per-direction keys, explicit 64-bit counters, HMAC-SHA256-128 tags, and an RFC 6479-style window. It provides integrity and replay protection but no confidentiality and no forward secrecy.
- **If dependencies are allowed** (`cryptography` on the PC; BouncyCastle, or minSdk 33, on Android): use `Noise_NNpsk0_25519_ChaChaPoly_SHA256` with a 256-bit QR PSK. Per-packet overhead is about 24–32 bytes, and it adds forward secrecy and encryption.

### Cited Findings
- **Noise PSK patterns.** `NNpsk0` is `-> psk, e` / `<- e, ee`. `XXpsk3` adds static keys and puts the PSK in the third message. `psk0` mixes the PSK at the start of the first message — [Noise spec §9.4](https://raw.githubusercontent.com/noiseprotocol/noise_spec/master/noise.md)
- **Noise transport and rekey.** Tags are 128 bits and messages are ≤65535 bytes. The nonce is a 64-bit counter that is not transmitted, so UDP applications must send `n` explicitly (§11.4). `Rekey()` is application-driven — [Noise spec §11.3, §15.1](https://raw.githubusercontent.com/noiseprotocol/noise_spec/master/noise.md)
- **WireGuard** uses `Noise_IKpsk2_25519_ChaChaPoly_BLAKE2s`:
  - Handshake initiation is 148 bytes and the response is 92 bytes.
  - The transport header is 16 bytes (type, receiver index, 64-bit counter) plus a 16-byte Poly1305 tag, so 32 bytes of overhead per packet. The keepalive is the empty transport message.
  - Handshake initiation is rate-limited to 50/s (`HandshakeInitationRate`).
  - Source: [wireguard-go device/noise-protocol.go](https://raw.githubusercontent.com/WireGuard/wireguard-go/master/device/noise-protocol.go), [constants.go](https://raw.githubusercontent.com/WireGuard/wireguard-go/master/device/constants.go)
- **DTLS 1.3** uses a variable-length, compact header with encrypted record numbers (§4.2.3). BoringSSL's code notes a minimal 2-byte header plus 16-byte AEAD overhead — [RFC 9147](https://www.rfc-editor.org/rfc/rfc9147.html), [BoringSSL dtls_record.cc](https://boringssl.googlesource.com/boringssl/+/HEAD/ssl/dtls_record.cc). RFC 9147 is updated by RFC 9853, per the search summary.
- **Android XDH** is available only from API 33 — [Android KeyAgreement reference](https://developer.android.com/reference/javax/crypto/KeyAgreement)

### Inferences
- **Per-packet overhead for a 32-byte input payload:**

  | Option | Overhead per packet | Total packet | Notes |
  |---|---|---|---|
  | Current | 8 B | 40 B | No counter field visible; the seq is presumably inside the payload |
  | WireGuard-lite (HMAC) | 1 type + 8 ctr + 16 tag = 25 B | 57 B | 49 B with an 8-byte tag |
  | Noise transport | 8 explicit nonce + 16 tag = 24 B | 56 B | Optional type byte |
  | WireGuard | 32 B | 64 B | |
  | DTLS 1.3 | about 2–5 B header + 16 B tag | about 50–53 B | |

  All of these are trivial next to the 28-byte IP/UDP header and Wi-Fi framing. Latency cost is microseconds: the measured Python rate of about 400k SHA-256+HMAC operations per second implies about 2.5 µs per HMAC in CPython, and native Kotlin `Mac` is faster.
- **DTLS 1.3 is impractical here.** Android's platform JSSE/Conscrypt has no DTLS API, and Python stdlib `ssl` has none either. It would need wolfSSL/mbedTLS/BoringSSL bindings on both ends, and certificate or PSK management adds complexity. Not recommended.
- **Noise_NNpsk0 with a QR PSK** is the cleanest "real protocol" option if dependencies are acceptable:
  - Python: `cryptography` (X25519, ChaCha20Poly1305) or `noiseprotocol`.
  - Kotlin: Android `Cipher` supports ChaCha20-Poly1305 (believed API 28+; not verified this session), but X25519 needs API 33 or BouncyCastle.
  - Use explicit nonces plus the Q4 sliding window.
- **Don't use a PIN as the Noise PSK** (Q1/Q2). Noise explicitly requires a 256-bit entropy PSK.
- **Encryption.** Controller input is low-sensitivity, so integrity-only HMAC is a defensible stdlib-only choice. If the app ever sends text input (chat or keyboard), add encryption; that requires AES-GCM/ChaCha via `cryptography` in Python.

### Gaps
- I did not verify the Android API level for `ChaCha20/Poly1305/NoPadding`, or whether Conscrypt exposes DTLS. Both need a check against developer.android.com.
- I did not benchmark Noise or DTLS handshake latency on phones.

## Q6. What does the threat model look like for gaming on shared LANs (dorms, LAN parties)?

### Takeaway
On shared Wi-Fi or Ethernet, assume an attacker on the same L2 segment who can sniff, spoof source IPs and inject UDP packets. The highest-impact threat is input injection into a game or into the PC. The current design is fully exposed: the default PIN is public, a non-default PIN is crackable from one packet, and old packets are replayable. Eavesdropping is lower impact. DoS cannot be prevented on a shared LAN, only contained.

### Cited Findings
- **Online throttling.** NIST relies on it to make short numeric secrets acceptable: at most about 100 consecutive failures, with activation secrets of 6+ digits — [NIST SP 800-63B-4](https://pages.nist.gov/800-63-4/sp800-63b/authenticators). It is only meaningful when the secret cannot be tested offline (Q1).
- **Fast feedback on guesses.** Noise warns that attackers may "receive rapid feedback on whether guesses for authentication data are correct" in some deployments, which motivates 128-bit tags — [Noise spec §15.1](https://raw.githubusercontent.com/noiseprotocol/noise_spec/master/noise.md)
- **WireGuard's DoS limits.** It caps handshake initiations (`HandshakeInitationRate = 1s/50`) and has an under-load mode (`UnderLoadAfterTime`) with cookies (`CookieRefreshTime = 120s`) — [wireguard-go constants.go](https://raw.githubusercontent.com/WireGuard/wireguard-go/master/device/constants.go)

### Inferences
- **Threats, ranked:**
  1. **Input injection or hijack.** Forged frames move the victim's character, or the mouse and keyboard if the bridge maps to them. This could be a real remote-control-of-PC risk. Today it takes only the public default PIN, or one sniffed packet to crack a custom PIN.
  2. **Replay** of recorded frames (Q4).
  3. **Session or address hijack.** If the bridge "follows" whatever source IP sends valid-looking packets, the session can be taken over. Update the peer address only after a packet authenticates *and* has a new counter, which is WireGuard-style roaming.
  4. **Rumble/PING spoofing** toward the phone: annoyance, battery drain.
  5. **Eavesdropping:** reveals play inputs, and timing could be cheat-relevant in competitive LAN play. It matters more if text input is ever sent.
  6. **DoS:** UDP floods or bogus handshakes. These cannot be prevented on a shared L2, so mitigate:
     - drop packets cheaply (window check before MAC, per-source token bucket);
     - rate-limit handshakes (for example 5/s per IP and 50/s global);
     - never allocate state before a valid MAC'd HELLO;
     - keep the pairing port closed except during an explicit "pairing mode" window.
- **On WPA2-Personal networks** (shared passphrase), anyone holding the passphrase who captures a client's 4-way handshake can typically decrypt that client's traffic. Do not count on Wi-Fi encryption as the trust boundary on shared networks.
- **Concrete recommendation set** (in priority order):
  1. Remove the hardcoded PIN.
  2. Pair via QR with a 256-bit random key. Optionally, use a SPAKE2/CPace 6-digit flow, which needs dependencies.
  3. Run a per-connection nonce handshake with HKDF to per-direction session keys.
  4. Use 64-bit explicit counters with a 64/128-bit sliding window and no rollback; reconnect means a new handshake.
  5. Use HMAC-SHA256 truncated to 16 bytes, or keep 8 bytes; it is acceptable once the key is strong.
  6. Rekey about every 2–10 minutes.
  7. Bind the session to the authenticated peer.
  8. Let the PC bridge list paired devices and allow revocation.
  9. Show a visible "controller connected" indicator on the PC.
  10. Rate-limit pairing attempts and keep pairing mode time-boxed (about 60 s).

### Gaps
- I found no primary sources this session specific to LAN-party or dorm network attacks on game controllers or remote-input apps. The threat ranking above is reasoned from the protocol analysis, not cited incidents.
- The WPA2-PSK decryption point is from general knowledge and could not be sourced this session.
