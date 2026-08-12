# microG RCS for Google Messages — grounded facts (2026-08-12)

Primary sources: microG/GmsCore issue #2994 (bounty) + full comment thread; microG source (GmsService.java, AndroidManifest.xml); GSMA RCC.14; issuetracker.google.com/issues/408010447.

## The bounty
- microG/GmsCore #2994 "[BOUNTY] RCS Support", state OPEN, now $14,999 (started $5000, unpluggederan via BountyHub).
- Symptoms: (a) "RCS chats aren't available for this device"; (b) infinite "Setting up..." (phone-number auth never completes).
- Constraints: must work with recent Google Messages (old-only = half bounty); locked bootloader; NO root/Magisk. microG or AOSP/permission changes acceptable.

## What Google Messages RCS actually is (phhusson, nift4, unpluggederan)
- Google Messages is BOTH a standard RCS client (GSMA RCC.14 / Universal Profile) AND a client to Google's PROPRIETARY messaging network (Jibe Cloud).
- If your carrier runs a true RCS server → GMessages acts as standard RCS client, NO Play Integrity issue.
- If not → GMessages registers to Google's proprietary Jibe backend, which DOES gate on GMS/attestation.
- Jibe talks to device directly over DATA, authenticates via SMS; works even on carriers w/o native RCS.
- Google explicitly WON'T open the proprietary Jibe backend to 3rd-party clients (issuetracker 408010447 c3). Registration needs a Firebase token → GMS integration required.
- Carrier-dependent empirically: Google Fi worked on latest microG (seachai); T-Mobile stuck "Setting up".

## Dead ends (ruled out by maintainers)
- GSF (Google Services Framework): obsolete, dead push API, NOT the path. (unpluggederan)
- Full IMS/VoLTE/VoWiFi stack: red herring. Carrier-specific, different OS layer (telephony), Jibe bypasses carrier IMS. The "microG lacks IMS" guide was AI-generated misconception. (unpluggederan)
- RustyRcs (github.com/Hirohumi/RustyRcs): real open RCS impl but no server to connect to for Google's proprietary net; huge plumbing gap. (phhusson)
- Building a standard-compliant RCS client that reaches "everywhere iPhone RCS works" does NOT satisfy the bounty — Google Messages compatibility is the required outcome. (nift4)

## RCS provisioning mechanics (RCC.14; phhusson iOS capture; benwaffle)
Three special things in the provisioning HTTP flow to the ACS (Autoconfiguration Server):
1. Client certificate upload (RCC.14 §2.12): `client_certificate_upload`; used to derive `opaque` in SIP auth. iOS certs from "Apple App Attestation CA"; spec wants cert from trusted root, privkey in hardware keystore.
2. Client authenticity / app attest (RCC.14 §2.11): `client_authenticity_support`, challenge/response, proof in `client_authenticity_result_1`. (Play Integrity / Apple AppAttest.)
3. Phone-number validation via EAP-AKA (RCC.14 §2.13) returning temp JWT uploaded as `as_temp_token`. Google does this through **GMS Constellation (Phone device verification)** following RCC.14 §C.3 & D. Endpoint Google=`ts43.eas3.msg.t-mobile.com`, Apple=`eas3.msg.t-mobile.com`.
- AOSP already has the TS43 flow: `frameworks/libs/service_entitlement` (source.android.com/docs/core/connect/ims-service-entitlement).
- Header `gmscore_instance_id_token = base64url(CompositeToken{ iid_token, pia_token })`. Value comes from `com.google.android.gms.asterism.IAsterismApiService.getAsterismConsent`. (benwaffle; Samsung RCS uses the same.)
  - iid_token = Instance ID / FCM token (microG HAS FCM/GCM via its own impl).
  - pia_token = Play Integrity Attestation token (microG has DroidGuard; Play Integrity partial).
- STRONG signal from thread: RCS is registering WITHOUT device attestation (neither Device nor Strong Integrity) on some setups → the blocker is likely the missing GMS provisioning APIs, not attestation.

## microG source state (the "missing component") — CONFIRMED from source
`play-services-basement/.../common/GmsService.java` DECLARES these GMS service IDs:
- `CONSTELLATION(155, "com.google.android.gms.constellation.service.START")`
- `RCS(189, "com.google.android.gms.rcs.START")`
- `ASTERISM(199, "com.google.android.gms.asterism.service.START")`
- `SERVICE_ENTITLEMENT(359)`
- `PLAY_INTEGRITY_API(370)`, `PLAY_INTEGRITY_AUTOPROTECT(371)`
`play-services-core/src/main/AndroidManifest.xml` registers intent-filter <action>s for asterism.service.START (l.1375), constellation.service.START (l.1401), rcs.START (l.1454).
BUT code search finds NO handler implementations: no `getAsterismConsent`, no `RcsService`, no `ConstellationService`, no `IAsterism*`. → The service IDs/actions are enumerated & manifest-registered but the API methods are UNIMPLEMENTED. A bind succeeds; the actual provisioning call returns unsupported / never completes → "Setting up..." hangs.

## Prior attempts in the thread (all failed / stubs)
- aybanda: "RCS service with SMS permissions + TelephonyManager" — stub only, no protocol; tester still stuck "Setting up".
- vishwamartur PR #3044: AI-generated IRcsService/RcsService stub; dismissed by maintainers as non-functional AI PR.
- Manifest permission tweak floated (quimodotcom): change SEND_SMS/READ_SMS block, add `<uses-feature android:name="android.hardware.telephony" android:required="false"/>` — did not fix.
- Installing the PR's com.android.vending broke microG account loading in GMessages.

## Working hypothesis for the campaign
The missing microG component is a functional implementation of the GMS provisioning APIs Google Messages calls during RCS setup — chiefly:
(1) Asterism `getAsterismConsent` → returns CompositeToken(iid_token from microG FCM InstanceID, pia_token from microG Play Integrity/DroidGuard), used as `gmscore_instance_id_token`.
(2) Constellation "phone device verification" → the TS43/EAP-AKA `as_temp_token` (RCC.14 §C.3/§D). AOSP `service_entitlement` is a transplantable reference.
These let Google Messages complete the ACS provisioning POST and finish "Setting up". Attestation (Play Integrity) appears NOT strictly required now, so DroidGuard/pia may be stubbable. Carrier-dependence (T-Mobile vs Fi) is an orthogonal, uncontrollable variable → success metric must be per-carrier.

## Open unknowns to resolve in Discovery
- Exact AIDL surface of Constellation & Asterism services that GMessages binds (method signatures).
- Whether pia_token can be empty/dummy or must be a valid Play Integrity token.
- Whether the ts43 EAP-AKA flow requires SIM EAP-AKA (carrier IMSI/Ki) or a Google-issued JWT path.
- Which recent GMessages version is the test target; how to capture the ACS 403 vs success.
- GrapheneOS thread specifics (sandboxed Play + permission grants) — WebFetch blocked by JS; retry via alt source.
