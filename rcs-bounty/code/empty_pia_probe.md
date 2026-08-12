# Gate-zero experiment: the empty-pia provisioning probe

**Question (the single make-or-break unknown):** does the Google RCS ACS enforce
a *valid* Play Integrity `pia_token`, or is it merely carried?

If **not enforced**, microG can ship the Asterism handler with an empty pia and
skip the hardest, most fragile piece (DroidGuard-produced Play Integrity). If
**enforced**, the minimal-glue path is capped on the proprietary network and
only true-carrier-RCS numbers are reachable.

## Why this is credible to try
- Thread reports (microG/GmsCore#2994) of RCS registering **without** enforced
  Device/Strong Integrity on some setups (seachai: Google Fi worked).
- Regrounding downgraded the "attestation wall" belief to *weakened*.

## Procedure (on a real device — not automatable here)
1. Build microG with the Asterism handler, `PIA_ENABLED = false`
   (`CompositeToken` field 2 omitted; verified by `rcs/composite_token.py`).
2. Also build the Constellation handler (number verification), since without a
   number token provisioning cannot complete regardless of pia.
3. Install on a **locked-bootloader, un-rooted** device + a recent Google
   Messages. Provision a SIM whose carrier uses Google's Jibe backend.
4. Trigger RCS setup. Capture the ACS exchange (mitmproxy on a test network, or
   microG debug logging of the provisioning POST/response code).
5. **Outcomes**
   - `200` / registration completes → **pia not enforced**: ship empty pia.
   - `403` with an authenticity error → **pia enforced**: wire DroidGuard
     (`PIA_ENABLED = true`) and repeat; if still `403`, the microG path is
     capped for that carrier.
6. Repeat per carrier (Jibe-hosted vs self-hosted) → the per-carrier success map.

## Success metric
Per-carrier: "Setting up" resolves and an RCS message sends+receives on ≥1
carrier, no root, locked bootloader. Universal success is NOT promised (carrier
is an independent variable).
