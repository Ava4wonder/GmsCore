// microG RCS bounty (#2994) — minimal-glue design.
// AIDL surface Google Messages binds during RCS provisioning, action
// "com.google.android.gms.asterism.service.START" (GmsService.ASTERISM = 199).
//
// getAsterismConsent returns the value used for the provisioning HTTP header
// gmscore_instance_id_token = base64url(CompositeToken{ iid_token=1, pia_token=2 }).
// Structure per reverse-engineering on #2994 (benwaffle) and Samsung RCS.
//
// NOTE: exact method signatures must be confirmed by dumping the real
// com.google.android.gms.asterism.internal interface from a Google Messages /
// GMS APK (see IMPLEMENTATION.md, step "confirm AIDL"). This file encodes the
// observed shape so the handler can be built and unit-tested now.
package com.google.android.gms.asterism.internal;

import com.google.android.gms.common.api.internal.IStatusCallback;

interface IAsterismApiService {
    // Returns the base64url(CompositeToken) string for this app instance.
    // consentContext is the opaque request blob Google Messages passes.
    void getAsterismConsent(in IStatusCallback callback, in byte[] consentContext) = 0;
}
