#!/usr/bin/env python3
"""
Deterministic APK signing key from one secret seed (CI secret MAHDI_SIGNING_SEED).

Every CI run derives the same RSA-3072 key and the same self-signed certificate, so each
new APK installs as an update over the previous one (no uninstall, no data loss). Nothing
is stored in the repository; the seed lives only in GitHub Actions secrets.

  derive_keystore.py OUT.p12 PASSWORD    (seed is read from env MAHDI_SIGNING_SEED)

Prints only the SHA-256 fingerprint of the certificate, which is public information.
"""
import datetime
import hashlib
import hmac
import os
import sys

from cryptography import x509
from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import rsa
from cryptography.hazmat.primitives.serialization import pkcs12
from cryptography.x509.oid import NameOID

SMALL_PRIMES = [p for p in range(3, 20000) if all(p % d for d in range(2, int(p ** 0.5) + 1))]


class Drbg:
    """HMAC-SHA256 counter-mode stream keyed by the seed (deterministic)."""

    def __init__(self, seed: bytes, label: bytes):
        self.key = hashlib.sha256(b"mahdi-finance/apk-signing/v1|" + label + b"|" + seed).digest()
        self.ctr = 0

    def take(self, n: int) -> bytes:
        out = b""
        while len(out) < n:
            self.ctr += 1
            out += hmac.new(self.key, self.ctr.to_bytes(8, "big"), hashlib.sha256).digest()
        return out[:n]


def probable_prime(n: int, rng: Drbg, rounds: int = 64) -> bool:
    for p in SMALL_PRIMES:
        if n % p == 0:
            return n == p
    d, s = n - 1, 0
    while d % 2 == 0:
        d //= 2
        s += 1
    for _ in range(rounds):
        a = 2 + int.from_bytes(rng.take(48), "big") % (n - 3)
        x = pow(a, d, n)
        if x in (1, n - 1):
            continue
        for _ in range(s - 1):
            x = pow(x, 2, n)
            if x == n - 1:
                break
        else:
            return False
    return True


def prime(bits: int, rng: Drbg, e: int) -> int:
    c = int.from_bytes(rng.take(bits // 8), "big") | (0b11 << (bits - 2)) | 1
    while True:
        if (c - 1) % e != 0 and probable_prime(c, rng):
            return c
        c += 2


def derive(seed: bytes):
    e = 65537
    p = prime(1536, Drbg(seed, b"p"), e)
    q = prime(1536, Drbg(seed, b"q"), e)
    if p == q:
        raise SystemExit("degenerate seed")
    if p < q:
        p, q = q, p
    n = p * q
    lam = (p - 1) * (q - 1) // __import__("math").gcd(p - 1, q - 1)
    d = pow(e, -1, lam)
    key = rsa.RSAPrivateNumbers(
        p, q, d, d % (p - 1), d % (q - 1), pow(q, -1, p), rsa.RSAPublicNumbers(e, n)
    ).private_key()
    name = x509.Name([
        x509.NameAttribute(NameOID.COMMON_NAME, "MAHDI FINANCE"),
        x509.NameAttribute(NameOID.ORGANIZATION_NAME, "MAHDI FINANCE"),
    ])
    serial = int.from_bytes(Drbg(seed, b"serial").take(16), "big") >> 1
    cert = (
        x509.CertificateBuilder()
        .subject_name(name)
        .issuer_name(name)
        .public_key(key.public_key())
        .serial_number(serial)
        .not_valid_before(datetime.datetime(2026, 1, 1, tzinfo=datetime.timezone.utc))
        .not_valid_after(datetime.datetime(2076, 1, 1, tzinfo=datetime.timezone.utc))
        .sign(key, hashes.SHA256())  # RSA PKCS#1 v1.5: deterministic, so the certificate is identical
    )
    return key, cert


def main(argv):
    seed = os.environ.get("MAHDI_SIGNING_SEED", "").encode()
    if len(seed) < 32:
        raise SystemExit("MAHDI_SIGNING_SEED must be at least 32 characters")
    key, cert = derive(seed)
    blob = pkcs12.serialize_key_and_certificates(
        b"mahdi", key, cert, None, serialization.BestAvailableEncryption(argv[2].encode())
    )
    with open(argv[1], "wb") as f:
        f.write(blob)
    print("certificate SHA-256:", cert.fingerprint(hashes.SHA256()).hex(":").upper())


if __name__ == "__main__":
    main(sys.argv)
