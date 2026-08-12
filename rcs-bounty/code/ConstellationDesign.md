# Constellation number-verification handler (design)

**Service:** `com.google.android.gms.constellation.service.START` (`GmsService.CONSTELLATION = 155`).

**Role in RCS provisioning (RCC.14):** during provisioning to the ACS, Google
Messages needs a **phone-number-ownership proof**. The GSMA flow is
EAP-AKA over HTTPS (TS.43 "service entitlement"), producing a temporary token
(`as_temp_token`, RCC.14 §2.13, Google routes it via GMS Constellation, Annex
C.3/D). Endpoint pattern: `ts43.eas3.msg.<carrier>` (Google) — cf. Apple's
`eas3.msg.<carrier>`.

## Reusable reference — do NOT reinvent
AOSP already implements the TS.43/EAP-AKA exchange:
`frameworks/libs/service_entitlement`
(source.android.com/docs/core/connect/ims-service-entitlement). The microG
handler should transplant / adapt this rather than write EAP-AKA from scratch.

## Handler shape (mirrors AsterismApiService)
```
class ConstellationService : BaseService(TAG, GmsService.CONSTELLATION) {
  override fun handleServiceRequest(cb, req, svc) {
    cb.onPostInitCompleteWithConnectionInfo(SUCCESS,
        ConstellationServiceImpl(context, req.packageName), connInfo())
  }
}
class ConstellationServiceImpl(ctx, pkg) : IConstellationService.Stub() {
  // getPhoneNumberVerification / getIidToken (exact names TBD on-device):
  //   1. read SIM IMSI + run EAP-AKA against the carrier ts43 endpoint using
  //      the AOSP service_entitlement flow;
  //   2. return the temp token (as_temp_token) Google Messages uploads.
}
```

## Open credential question (gate for this handler)
EAP-AKA authenticates with the SIM's secret key (Ki) via the baseband
`SIM_AUTHENTICATION` (`TelephonyManager.getIccAuthentication`), which needs
`READ_PRIVILEGED_PHONE_STATE` **or** the carrier-privilege certificate — NOT
root. Two sub-cases to test on-device:
  - **A. SIM EAP-AKA path** works from an app holding the right telephony
    permission → microG performs the exchange itself.
  - **B. Google-issued JWT path**: if Google's ts43 flow expects a Google
    identity token instead of SIM EAP-AKA, microG must obtain it via the account
    — reuse the existing microG auth. Determined by capturing one provisioning
    exchange (see IMPLEMENTATION.md).

## Manifest
Register the service under the `constellation.service.START` action (already
declared in microG's AndroidManifest at line ~1401) and point it at
`ConstellationService`.
