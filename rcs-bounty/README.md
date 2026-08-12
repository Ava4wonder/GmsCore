# microG RCS for Google Messages — research + implementation trials (bounty #2994)

This directory records an end-to-end investigation of
[microG/GmsCore#2994](https://github.com/microg/GmsCore/issues/2994) — enabling
Google Messages RCS to work under microG on a locked-bootloader, un-rooted
device. It was produced by a **Genesis** meta-research program (15 rounds) handed
off to a **Discovery** campaign (30 auditable actions) that verified the diagnosis
against microG's real source.

## TL;DR conclusion
The RCS blocker is a **bounded, missing-handler gap**, not an attestation wall and
not a missing IMS stack:

- microG's `GmsService.java` **declares** `CONSTELLATION(155)`, `RCS(189)`,
  `ASTERISM(199)`, `SERVICE_ENTITLEMENT(359)`, `PLAY_INTEGRITY(370)` and registers
  their manifest actions, but ships **no AIDL and no handler** for them — so a
  Google Messages bind resolves to no usable interface and provisioning hangs at
  the indefinite **"Setting up…"**.
- microG **already ships the ingredients**: `play-services-iid` (Instance ID →
  `iid_token`) and `play-services-droidguard` (Play Integrity → `pia_token`).
- Google Messages needs two GMS-produced provisioning inputs (RCC.14):
  1. `gmscore_instance_id_token = base64url(CompositeToken{ iid_token=1, pia_token=2 })`
     from `IAsterismApiService.getAsterismConsent` — **wire format reproduced &
     replicated** in `code/composite_token.py`.
  2. a phone-number-ownership temp token via **TS.43/EAP-AKA** routed through
     Constellation — **transplantable from AOSP** `frameworks/libs/service_entitlement`.

The single make-or-break unknown is whether the ACS **enforces** a valid
`pia_token`; field reports suggest not on some carriers, so the plan tests an
**empty-pia "gate-zero" probe** first. Success is defined **per-carrier**.

## What is / isn't claimed
This is a **source-verified design + code skeleton**, not a shipped, device-tested
fix. No physical device/SIM was available, so the AIDL signatures, the Instance ID
scope, the EAP-AKA credential path, and pia enforcement remain to be confirmed
on-device. The central experiment was concluded **inconclusive** on purpose.

## Layout
- `code/` — the concrete deliverable: `composite_token.py` (proof of the wire
  format), `AsterismApiService.kt` (handler over microG's iid+droidguard),
  `aidl/…/IAsterismApiService.aidl`, `ConstellationDesign.md`,
  `AndroidManifest-snippet.xml`, `empty_pia_probe.md`, `IMPLEMENTATION.md`.
- `genesis/` — the 15-round Genesis program: state, human-readable report,
  frozen checkpoint, and the per-round result payloads (`rounds/`).
- `discovery/` — the 30-action Discovery ledger, views, config, and episodes.
- `RCS_FACTS.md` — the grounded primary-source fact base (issue thread, RCC.14,
  the CompositeToken structure, carrier evidence).

Every trial is recorded so the reasoning is auditable; nothing here was invented
from memory — the microG facts come from cloning the repo at HEAD.
