# microG RCS for Google Messages — implementation plan (bounty #2994)

Result of a Genesis (15-round) research program + a Discovery campaign that
**source-verified** the gap in cloned microG GmsCore at HEAD.

## The diagnosis (verified in real source)
- `play-services-basement/.../GmsService.java` declares the RCS-relevant GMS
  service IDs: **CONSTELLATION(155), RCS(189), ASTERISM(199),
  SERVICE_ENTITLEMENT(359), PLAY_INTEGRITY(370)**, and the manifest registers
  their `*.START` actions.
- **No handler, and no AIDL, exists** for constellation/asterism/rcs anywhere in
  the tree (verified by code search returning nothing). So a Google Messages
  bind to these actions resolves to no usable interface → the provisioning call
  never returns → the user sees an indefinite **"Setting up…"**.
- microG **already ships the ingredients**: `play-services-iid` (Instance ID →
  `iid_token`) and `play-services-droidguard` (Play Integrity → `pia_token`).

So the fix is a **bounded missing-handler gap**, not an attestation wall and not
a missing IMS stack (both retired during regrounding).

## What Google Messages actually needs (RCC.14 provisioning)
1. **`gmscore_instance_id_token`** header = `base64url(CompositeToken{ iid_token=1,
   pia_token=2 })`, produced by
   `com.google.android.gms.asterism.IAsterismApiService.getAsterismConsent`.
   Wire format reproduced and replicated in `rcs/composite_token.py`.
2. **Phone-number-ownership proof** (`as_temp_token`) via TS.43/EAP-AKA, routed
   through **Constellation**. Transplantable from AOSP
   `frameworks/libs/service_entitlement`.

## The build (files in this workspace)
| Piece | File | Status |
|---|---|---|
| CompositeToken wire format (proof + gate-zero) | `rcs/composite_token.py` | reproduced + replicated |
| Asterism handler (iid+pia assembly) | `rcs/AsterismApiService.kt` | design skeleton over microG APIs |
| Asterism AIDL | `rcs/aidl/.../IAsterismApiService.aidl` | observed shape (confirm on-device) |
| Constellation number-verification | `rcs/ConstellationDesign.md` | design + AOSP reuse |
| Manifest wiring | `rcs/AndroidManifest-snippet.xml` | ready |
| Gate-zero probe | `rcs/empty_pia_probe.md` | procedure |

## Order of work (each step kills a branch cheaply)
1. **Confirm the AIDL** by dumping `com.google.android.gms.asterism.internal`
   and `...constellation...` from a Google Messages / GMS APK (baksmali). The
   skeletons encode the observed shape; this pins exact method signatures.
2. **Wire Asterism** over `play-services-iid` + `play-services-droidguard`,
   `PIA_ENABLED=false` first.
3. **Wire Constellation** by adapting AOSP `service_entitlement` (resolve the
   SIM-EAP-AKA vs Google-JWT credential question by capturing one exchange).
4. **Run the gate-zero empty-pia probe** (`rcs/empty_pia_probe.md`) on a
   Jibe-hosted carrier, locked bootloader, no root.
5. **Per-carrier map**: repeat across carriers; report per-carrier pass/fail.

## Acceptance (from the Genesis deliverable standards)
- BINDING: device-tested send+receive on microG; locked bootloader, no root; no
  regression to account/FCM (a prior PR broke account login by bundling
  `com.android.vending` — do not do that).
- DIFFERENTIATING: recent Google Messages (old-only = half bounty).
- CONTESTABLE: success reported **per carrier**, not claimed universal;
  token assembly kept maintainable (localized to changed fields).

## Honest limitations
- No physical device / SIM in this environment: the AIDL signatures, the IID
  audience/scope, the EAP-AKA credential path, and pia enforcement are **not**
  device-confirmed here. The campaign settles the *design and wire format* and
  isolates the one make-or-break experiment (empty-pia). It does not claim a
  shipped, device-tested fix.
