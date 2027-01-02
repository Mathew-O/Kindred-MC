#!/usr/bin/env python3
"""Seals the players' record (F-26e) so that only the private archive can open it: the repository is public, and so are its runs' files.

  tools/eval/sealed.py public        prints the public key that belongs to RECORD_KEY; the archive's workflow runs it, nobody else can

RECORD_KEY is a long random password that the owner makes and keeps in the kindred-archive environment. No agent makes, sees or holds it.
The public key is worked out from it and lives in record-key.txt. With that file missing nothing can be sealed, and so no record is kept:
that is the switch. Needs PyNaCl; a sealed box is X25519 with a fresh key a file, and can't be opened by who made it.
"""
import os
import re
import sys
from pathlib import Path

PUBLIC = Path(__file__).with_name("record-key.txt")
SEALED = ".sealed"


def private(password):
    import nacl.public
    import nacl.pwhash
    password = password.strip()
    if len(password) < 32 or len(set(password)) < 12:
        raise ValueError("RECORD_KEY must be a random password of 32 characters or more")
    seed = nacl.pwhash.argon2id.kdf(32, password.encode(), b"kindred-record-1", opslimit=nacl.pwhash.argon2id.OPSLIMIT_MODERATE,
                                    memlimit=nacl.pwhash.argon2id.MEMLIMIT_MODERATE)
    return nacl.public.PrivateKey(seed)


def public():
    """The key records are sealed to, or None when none has been set up."""
    import nacl.public
    if not PUBLIC.is_file():
        return None
    text = PUBLIC.read_text(encoding="ascii").strip()
    if not re.fullmatch("[0-9a-f]{64}", text):
        raise ValueError("record-key.txt does not hold a public key")
    return nacl.public.PublicKey(bytes.fromhex(text))


def seal(data, key):
    import nacl.public
    return nacl.public.SealedBox(key).encrypt(data)


def unseal(data, key):
    import nacl.public
    return nacl.public.SealedBox(key).decrypt(data)


if __name__ == "__main__":
    if sys.argv[1:] != ["public"]:
        raise SystemExit(__doc__)
    try:
        print("The public key for tools/eval/record-key.txt: " + bytes(private(os.environ.get("RECORD_KEY", "")).public_key).hex())
    except ValueError as wrong:
        raise SystemExit("::error::%s" % wrong)
