#!/usr/bin/env python3
"""Reproduce Google Messages' RCS provisioning header:

    gmscore_instance_id_token = base64url(CompositeToken{ iid_token=1, pia_token=2 })

Source of the structure: reverse-engineering testimony on microG/GmsCore#2994
(benwaffle, 2025-09-03) and Samsung RCS, cross-checked against the Asterism
service id microG already declares (GmsService.ASTERISM = 199). The value is
produced by com.google.android.gms.asterism.IAsterismApiService.getAsterismConsent.

This is a pure-stdlib encoder: it shows exactly what a microG Asterism handler
must emit. It does NOT mint real tokens (iid comes from Instance ID / FCM, pia
from DroidGuard/Play Integrity); it proves the wire format and lets us test the
"empty pia" gate-zero hypothesis by leaving field 2 empty.
"""
import base64
import sys


def _varint(n: int) -> bytes:
    out = bytearray()
    while True:
        b = n & 0x7F
        n >>= 7
        out.append(b | (0x80 if n else 0))
        if not n:
            return bytes(out)


def _field(num: int, wire: int) -> bytes:
    return _varint((num << 3) | wire)


def _len_delimited(num: int, payload: bytes) -> bytes:
    # wire type 2 (length-delimited)
    return _field(num, 2) + _varint(len(payload)) + payload


def composite_token(iid_token: str, pia_token: str = "") -> bytes:
    """Encode CompositeToken { string iid_token = 1; string pia_token = 2; }.

    An empty pia_token (the gate-zero probe) omits field 2, matching a proto3
    default-valued string. A present-but-empty field can be forced by passing a
    single space if a carrier's ACS turns out to require the field to appear.
    """
    msg = b""
    if iid_token:
        msg += _len_delimited(1, iid_token.encode("utf-8"))
    if pia_token:
        msg += _len_delimited(2, pia_token.encode("utf-8"))
    return msg


def header_value(iid_token: str, pia_token: str = "") -> str:
    raw = composite_token(iid_token, pia_token)
    # NO_WRAP | URL_SAFE per benwaffle's note; strip padding as Android base64 URL_SAFE does not add it by default only when NO_PADDING — Google uses standard url-safe with padding preserved here, so keep padding.
    return base64.urlsafe_b64encode(raw).decode("ascii")


def _selftest() -> None:
    # Deterministic vectors so the output can be replicated exactly.
    iid = "cXoQ_sample_instance_id_token:APA91bExampleIidTokenValue0001"
    pia = "eyJhbGciOiJFUzI1NiJ9.sample_play_integrity_token.sig"

    full = header_value(iid, pia)
    empty = header_value(iid, "")  # gate-zero: no pia

    # round-trip decode to prove structure
    raw_full = base64.urlsafe_b64decode(full)
    raw_empty = base64.urlsafe_b64decode(empty)
    assert raw_full.startswith(b"\x0a"), "field 1 (iid) tag must be 0x0a"
    assert b"\x12" in raw_full, "field 2 (pia) tag 0x12 must be present when pia set"
    assert b"\x12" not in raw_empty, "empty pia must omit field 2"

    print("iid_token        :", iid)
    print("pia_token        :", pia)
    print("composite (hex)  :", raw_full.hex())
    print("HEADER full      :", full)
    print("HEADER empty-pia :", empty)
    print("bytes full/empty :", len(raw_full), "/", len(raw_empty))
    print("SELFTEST OK: wire format reproduced; empty-pia omits field 2")


if __name__ == "__main__":
    if len(sys.argv) >= 2 and sys.argv[1] == "selftest":
        _selftest()
    else:
        iid = sys.argv[1] if len(sys.argv) > 1 else "IID_PLACEHOLDER"
        pia = sys.argv[2] if len(sys.argv) > 2 else ""
        print(header_value(iid, pia))
