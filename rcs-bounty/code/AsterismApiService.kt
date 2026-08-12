/*
 * microG RCS bounty (#2994) — minimal-glue design (Asterism handler).
 *
 * Implements the com.google.android.gms.asterism.service.START service that
 * Google Messages binds during RCS provisioning. It assembles the
 * gmscore_instance_id_token from microG's EXISTING building blocks:
 *   - iid_token  <- play-services-iid  (Instance ID / FCM registration)
 *   - pia_token  <- play-services-droidguard (Play Integrity), or empty for the
 *                   gate-zero probe (see IMPLEMENTATION.md).
 *
 * This follows microG's own service pattern (cf. PoTokensService,
 * PseudonymousIdService in play-services-core). It is a design skeleton: the
 * exact AIDL and the IID audience/scope must be confirmed on-device, but the
 * token assembly and wire format are settled (rcs/composite_token.py).
 */
package org.microg.gms.asterism

import android.content.Intent
import android.os.IBinder
import android.util.Base64
import android.util.Log
import com.google.android.gms.common.Feature
import com.google.android.gms.common.internal.ConnectionInfo
import com.google.android.gms.common.internal.GetServiceRequest
import com.google.android.gms.common.internal.IGmsCallbacks
import org.microg.gms.BaseService
import org.microg.gms.common.GmsService

private const val TAG = "GmsAsterism"

class AsterismApiService : BaseService(TAG, GmsService.ASTERISM) {
    override fun handleServiceRequest(callback: IGmsCallbacks, request: GetServiceRequest, service: GmsService) {
        val binder = AsterismApiServiceImpl(applicationContext, request.packageName)
        callback.onPostInitCompleteWithConnectionInfo(
            CommonStatusCodes.SUCCESS, binder, ConnectionInfo().apply {
                features = arrayOf(Feature("asterism", 1L))
            }
        )
    }
}

/**
 * Concrete IAsterismApiService.Stub. Kept transport-thin: all the real work is
 * the token assembly, delegated to [CompositeTokenAssembler].
 */
class AsterismApiServiceImpl(
    private val context: android.content.Context,
    private val callingPackage: String?
) : IAsterismApiService.Stub() {

    override fun getAsterismConsent(callback: IStatusCallback, consentContext: ByteArray?) {
        try {
            val assembler = CompositeTokenAssembler(context)
            // Gate-zero: pia may be empty (see BuildConfig / a debug flag) so we
            // can test whether the ACS enforces attestation before wiring DroidGuard.
            val header = assembler.gmscoreInstanceIdToken(includePia = PIA_ENABLED)
            Log.d(TAG, "getAsterismConsent for $callingPackage -> ${header.take(16)}… (${header.length} chars)")
            // The real interface returns the header via a result Bundle/parcel;
            // exact return path TBD on-device. Here we signal success.
            callback.onStatusResult(Status.SUCCESS, /* payload */ header)
        } catch (t: Throwable) {
            Log.w(TAG, "getAsterismConsent failed", t)
            callback.onStatusResult(Status.INTERNAL_ERROR, null)
        }
    }

    companion object {
        // Flip to true once the empty-pia gate-zero probe shows the ACS enforces attestation.
        var PIA_ENABLED = false
    }
}

/**
 * Assembles CompositeToken{ iid_token=1, pia_token=2 } and base64url-encodes it,
 * exactly as reproduced by rcs/composite_token.py.
 */
class CompositeTokenAssembler(private val context: android.content.Context) {

    fun gmscoreInstanceIdToken(includePia: Boolean): String {
        val iid = instanceIdToken()                       // from play-services-iid
        val pia = if (includePia) playIntegrityToken() else ""  // from DroidGuard
        val raw = encodeCompositeToken(iid, pia)
        return Base64.encodeToString(raw, Base64.URL_SAFE or Base64.NO_WRAP)
    }

    /** proto: string iid_token = 1; string pia_token = 2; */
    private fun encodeCompositeToken(iid: String, pia: String): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        if (iid.isNotEmpty()) writeStringField(out, 1, iid)
        if (pia.isNotEmpty()) writeStringField(out, 2, pia)
        return out.toByteArray()
    }

    private fun writeStringField(out: java.io.ByteArrayOutputStream, field: Int, value: String) {
        writeVarint(out, (field shl 3) or 2) // wire type 2, length-delimited
        val bytes = value.toByteArray(Charsets.UTF_8)
        writeVarint(out, bytes.size)
        out.write(bytes)
    }

    private fun writeVarint(out: java.io.ByteArrayOutputStream, valueIn: Int) {
        var value = valueIn
        while (true) {
            val b = value and 0x7F
            value = value ushr 7
            out.write(b or if (value != 0) 0x80 else 0)
            if (value == 0) return
        }
    }

    // --- integrations with existing microG subsystems (bind these to real APIs) ---

    /** Reuse play-services-iid: fetch an Instance ID token for the Google Messages/RCS scope. */
    private fun instanceIdToken(): String {
        // e.g. InstanceID.getInstance(context).getToken(GMS_SENDER_ID, SCOPE_GCM)
        // The audience/scope the Asterism composite expects must be confirmed on-device.
        return org.microg.gms.iid.bridge.RcsInstanceId.token(context)
    }

    /** Reuse play-services-droidguard to produce a Play Integrity (pia) token, when enabled. */
    private fun playIntegrityToken(): String {
        // e.g. DroidGuard "pia"/"attest" flow; empty string until the gate-zero
        // probe shows attestation is enforced.
        return org.microg.gms.droidguard.bridge.RcsPlayIntegrity.token(context)
    }
}
