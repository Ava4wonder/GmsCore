# Genesis: microG RCS for Google Messages

**Phase:** OPPORTUNITY  
**Status:** active  
**Iteration:** 15

## Directional dissatisfaction

Google Messages is the only widely available RCS client on Android, and it refuses to work under microG: users hit a persistent 'RCS chats aren't available for this device' or an indefinite 'Setting up...' where phone-number authentication never completes. Google has effectively monopolized RCS behind Play Services and device attestation, turning a GSMA-backed open standard (SMS successor, now adopted by Apple, dominant in North America) into a closed ecosystem that locks out de-Googled/microG users and app developers.

## Desired discontinuity

A concrete, root-free fix that lets recent Google Messages complete RCS registration and use RCS when running with microG on a device with a LOCKED bootloader (no Magisk/root). Preferred outcome: a change to microG (GmsCore) itself, or acceptable AOSP/permission changes, that supplies the missing component gating RCS setup. Recent developments suggest Google Messages no longer strictly requires device attestation for RCS, and GrapheneOS (Play sandbox + permission changes) users report success -- so the fix is likely a small, identifiable gap in microG rather than an intractable attestation break.

## Archaeological timeline

_No timeline yet._

## Historical decision points

- **Google built and operates a proprietary RCS backend (Jibe Cloud) and registers Google Messages users onto it directly over data (authenticated via SMS) even when the user's carrier runs no RCS server.** — solved: RCS adoption was stalled by fragmented, slow carrier deployments; Google wanted a single, ubiquitous rich-messaging network under its control to compete with iMessage/WhatsApp.; selected: Universal, Google-hosted RCS reachable from Google Messages on any carrier.; evidence: ev_phhusson, ev_nift4
- **Google placed GMS-issued tokens on the RCS provisioning path: a Constellation phone-device-verification temp token (RCC.14 EAP-AKA/TS43 as_temp_token) and an Asterism CompositeToken{iid_token, pia_token} sent as the gmscore_instance_id_token provisioning header.** — solved: Bind an RCS registration to a verified phone number and a Google-trusted app instance, for anti-abuse/anti-spam and identity, without relying on carrier IMS.; selected: Delegate number verification and app-instance authenticity to Play Services APIs (Constellation, Asterism, Instance ID, Play Integrity).; evidence: ev_phhusson, ev_benwaffle
- **microG enumerated the Constellation/RCS/Asterism/ServiceEntitlement/PlayIntegrity GMS service IDs and registered their manifest actions, but did not implement the API methods those services expose.** — solved: microG maps the full GMS service-ID space so clients can bind; but implementation is prioritized by observed demand and available reverse-engineering.; selected: Declare the service surface; leave RCS-provisioning methods unimplemented (effectively stubs).; evidence: ev_gmsservice, ev_manifest, ev_nohandler
- **Google declined to open its proprietary RCS backend or provisioning API to third-party clients.** — solved: Protect Google's control, spam posture, and product differentiation of the proprietary RCS network.; selected: Keep the proprietary backend closed; only Google Messages (and aligned partners like Apple on true-carrier RCS) may register to it.; evidence: ev_nift4

## Archaeology search audit

### Why can microG not complete Google Messages RCS provisioning: what historical decisions placed GMS-produced tokens on the RCS registration path, and is the microG blocker a missing implementation rather than an unbreakable attestation wall? (`completed`)

Databases: GSMA RCC.14 (via phhusson mapping), GitHub Issues (microg/GmsCore), GitHub code search (microg/GmsCore), Google IssueTracker  
Seed queries: 5; recursion: adjacent_system, backward_citation, capability_transfer  
Saturation: The upstream thread, microG source, and RCC.14 mapping triangulate on a single mechanism (missing GMS provisioning glue with an open attestation-enforcement question). Comments after 2025-09 repeat carrier-dependence rather than adding mechanism. Marginal return is low.  
Stopping reason: A coherent, multiply-sourced causal account with a concrete, testable microG gap was reached; the residual unknowns (exact AIDL surface, pia enforcement, per-carrier behavior) are execution questions for Discovery, not archival ones.

Limitations:
- No live device to capture the provisioning POST/403
- Full GSMA RCC.14 text not retrieved locally
- GrapheneOS forum thread (d/1353) failed to load (JS-only); its exact permission steps remain unverified
- GitHub code search may miss newly added or unindexed files


## Causal reconstructions and contradictions

- Hypothesis `ch_lockin` (70%): RCS provisioning depends on GMS tokens because Google deliberately coupled its proprietary RCS network to Play Services identity/anti-abuse primitives.  
  Mechanism: Jibe registration requires a verified-number temp token (Constellation) and an app-instance authenticity token (Asterism CompositeToken{iid,pia}); both are only emitted by GMS, so a device without GMS cannot present them.  
  Rivals: The GMS dependence is incidental legacy plumbing (connectRcs/sendRcsMessage etc. may be vestigial) rather than a deliberate gate, The block is really carrier IMS entitlement, not GMS
- Hypothesis `ch_microg_priority` (62%): microG left the RCS/Constellation/Asterism services as stubs because implementation looked low-value under the prior assumption that RCS required attestation microG could not supply, and because the provisioning surface was undocumented until recently.  
  Mechanism: microG's service map is generated broadly, but handlers are written on demand; RCS lacked both a documented surface and an apparent attestation workaround, so it stayed unimplemented while binds still resolved via the manifest.  
  Rivals: Handlers exist but in a module not indexed by code search, microG intentionally omitted RCS for legal/abuse reasons
- Contradiction `contra_attest` (open): Whether a valid Play Integrity attestation is required for Google Messages RCS is unresolved.

Archaeology gate: complete

## Childlike questioning

- **What seems wrong?** The setup step that stalls is the one where the phone must prove that its telephone number really belongs to it; on phones with the stand-in software this proof never completes, and the app either refuses outright or spins forever.
- **Why does it matter?** If the whole wall reduces to 'the phone could not prove it owns its number in the way the server expects,' then the problem is narrow and nameable, not a vague incompatibility. But it also raises a puzzle: the phone already receives text messages at that number, which is itself proof of ownership, so why is a separate, company-specific proof demanded on top of that?
- **Goal regression (why, again and again):**
  1. `means` Complete the number-ownership proof the server is waiting for — Because that unfinished proof is the exact point where setup stalls
  2. `means` Convince the server this phone legitimately holds this number — So the server is willing to register the number for the rich feature
  3. `means` Get the number registered for the feature — So messages to and from this number travel as rich messages
  4. `end` Participate in rich messaging under one's own phone number — Because the number is the identity through which friends reach the person
- **The regression stopped because:** Beyond 'the number is how people reach me' the whys just repeat the earlier ends about inclusion and freedom.
- **Is the assumed path the goal?** `means` — Have the stand-in software perform the same number-ownership proof the company's software would, so the server accepts it and setup finishes.
- **What else could work?** Let the ordinary ability to receive a text at the number stand as the proof, instead of a separate company-specific proof; Have the carrier vouch for the number directly, since the carrier already knows the number belongs to this line; Perform the exact proof the company's software performs, faithfully enough that the server cannot tell the difference; Ask the server for a simpler proof path that does not depend on the company's background software; Skip the separate proof on carriers where it turns out not to be required
- **What are the main parts?** The telephone number and the SIM that carries it; The carrier that issued the number; A remote server that decides whether the number is registered; A proof-of-ownership step the server waits for; The company's background software that normally produces that proof; The community stand-in that must produce it instead; The ordinary text-message channel, which already reaches the number
- **What could get in the way?** The exact form of proof the server expects is not written down where anyone outside the company can read it; The proof may be tied to the carrier, which would explain why one carrier finishes and another hangs; Producing the proof might require secret ingredients the company keeps inside its own software or servers; From outside, a missing proof and a rejected proof look identical: both just hang; The phone already proving it can receive texts is apparently not accepted as sufficient, for reasons not visible from outside
- **What must a good outcome do?** The number-ownership step reaches a definite accepted state on a phone with the stand-in software; After it, setup proceeds to a finished state rather than returning to the spinner; The reason it works is identified precisely enough to say whether it will hold across carriers and app versions; No unlocking or rooting is needed to produce the proof; Where success genuinely depends on the carrier, that dependence is stated as part of the answer rather than hidden

Socratic elenchus gate: complete

## Progressive Socratic inquiry

**Root question:** What exactly must microG supply for Google Messages to finish RCS provisioning, and is that a bounded implementation task rather than an unbreakable attestation wall?  
**Round:** 1  
**Coordination:** `simulated`  
**Stopping reason:** The provisioning surface is named and bounded, a reusable number-verification reference is found, and the single make-or-break unknown (pia enforcement) is isolated as the first Discovery experiment; further armchair analysis cannot resolve it without a device.

| Depth | Origin | Dimension | Contributor | Question | Answer |
|---:|---|---|---|---|---|
| 0 | planned | engineering | Working Engineer | Which exact GMS services and methods does Google Messages bind during RCS provisioning, and does microG implement any of them? | Google Messages binds the Constellation (com.google.android.gms.constellation.service.START, id 155), Asterism (id 199) and RCS (id 189) services, and the flow also touches ServiceEntitlement (359) and Play Integrity (370). microG declares all five service IDs and registers their manifest actions, but ships no class implementing getAsterismConsent, a Constellation phone-verification method, or an RCS provisioning service. Binds therefore succeed while the actual provisioning calls return nothing usable. |
| 1 | deduction | technical | Working Engineer | What is the internal structure of the gmscore_instance_id_token that microG must produce for provisioning? | The provisioning header gmscore_instance_id_token decodes to base64url(CompositeToken{ iid_token=1, pia_token=2 }). iid_token is an Instance ID (FCM) token; pia_token is a Play Integrity attestation. The value is produced by com.google.android.gms.asterism.IAsterismApiService.getAsterismConsent. Samsung's RCS uses the same construction, corroborating it. |
| 1 | deduction | technical | Scholarly Professor | What are the RCC.14 provisioning steps, and which of them specifically require a GMS-issued input? | RCC.14 client provisioning to the ACS involves three client-supplied mechanisms: (2.12) client_certificate_upload used to derive the SIP-auth opaque; (2.11) client authenticity/app-attest with a challenge-response proof; (2.13) EAP-AKA phone-number validation returning a temporary token uploaded as as_temp_token. Only (2.11) app-attest and the (2.13) number token are GMS-dependent for Google Messages; Google performs (2.13) via Constellation (Annex C.3/D). The rest is generic RCS a standards client already does. |
| 2 | abduction | engineering | Scholarly Professor | Is there an existing implementation of the TS43/EAP-AKA number-verification step microG can transplant rather than write from scratch? | Yes: AOSP frameworks/libs/service_entitlement implements the TS43 service-entitlement flow (EAP-AKA over HTTPS), which is exactly the mechanism behind the Constellation number-verification token. It is a license-compatible Android component microG can study or transplant, collapsing number verification from a research task to an integration task. |
| 1 | contradiction | physical | Mathematical Physicist | Is a valid Play Integrity attestation physically required for provisioning, or is the carried pia_token unenforced in practice? | Enforcement is genuinely open. Field reports show RCS registering without Device or Strong Integrity, yet the composite header still carries a pia_token, so attestation is presented but perhaps not enforced by the ACS, or enforced only on some carriers. Physically, an attestation is a key-signed measurement of device state: if the ACS enforces it, microG cannot forge one without the signing key, capping the approach; if it does not, microG can send an empty or DroidGuard-produced pia and still pass. |
| 2 | induction | physical | Mathematical Physicist | How much of provisioning success versus failure is explained by the carrier rather than the device software? | The carrier is a first-order variable. On identical latest-microG software, a Google Fi number completed provisioning while a T-Mobile number hung at 'Setting up'. So even a correct microG implementation will not yield universal success; the honest success metric is per-carrier, and some hangs (e.g. a carrier whose ACS demands something Google-only) are outside microG's control. |
| 1 | deduction | mathematical | Classical Theorist | How large is the implementation and validation surface (token sizes, and the carrier x Google-Messages-version test matrix)? | The surface is small. The CompositeToken is two short tokens; base64 inflates payload by 4/3 (~1.333x), negligible. The real validation cost is the test matrix = (target carriers) x (Google Messages versions); with a handful of each it is on the order of tens of cells, not thousands. The implementation surface is two GMS API handlers plus one number-verification exchange, not a full IMS/RCS stack. |
| 2 | deduction | technical | Classical Theorist | Reduced to primitives, is the blocker an identity proof (number ownership) or a trust proof (device attestation), and does microG already hold the ingredients? | Factored to primitives, the gate is two independent proofs: an identity proof (this device owns this number -> Constellation EAP-AKA temp token) and an instance-authenticity proof (this is a trusted app instance -> Asterism CompositeToken{iid,pia}). microG already holds ingredients for both: an Instance ID (FCM) token for iid, and DroidGuard/Play Integrity for pia; the missing piece is the glue that assembles and returns them through the Asterism and Constellation service methods. So the blocker is bounded glue over existing microG parts, not a missing fundamental capability -- except where a valid pia attestation is actually enforced. |

**Refined problem:** microG must implement the specific GMS provisioning glue Google Messages binds during RCS setup -- an Asterism getAsterismConsent returning CompositeToken{iid_token, pia_token} and a Constellation EAP-AKA number-verification token -- so the ACS provisioning POST completes, with the open risk that a valid Play Integrity pia_token may be enforced on some carriers.

**Hard constraints:**
- No root, locked bootloader
- Must work on recent Google Messages
- A key-signed attestation cannot be forged without the key
- Google will not open the proprietary backend

**Leverage points:**
- microG already has FCM Instance ID (iid) and DroidGuard (pia) building blocks
- AOSP service_entitlement provides a TS43 reference
- The services are already declared/manifested, so only handlers are missing

**Next questions:**
- Does an empty/dummy pia_token pass the ACS?
- Does microG's Instance ID token satisfy the iid_token format?
- Does the EAP-AKA step need SIM secrets or a Google JWT path?

Progressive elenchus gate: complete

## Framing adjudication

**Verdict:** `holds_narrowed` — The framing holds in narrowed form. The blocker is a concrete, bounded microG gap -- unimplemented Asterism/Constellation provisioning handlers -- not a full IMS stack and not necessarily an attestation wall. It is narrowed by an explicit gating risk (pia enforcement) to be resolved first, and by defining success per-carrier.

**Surviving claims:**
- `claim_fact_stub` microG declares Constellation/Asterism/RCS service IDs and manifest actions but implements no handler for their provisioning methods.
- `claim_inf_hang` The infinite 'Setting up...' is the visible effect of those unimplemented provisioning handlers.

**Killed claims:**
- `assume_attestation_wall` RCS on microG is impossible without defeating device attestation (SafetyNet/Play Integrity). — killed by Field evidence that RCS registers without enforced Device/Strong Integrity, plus microG already holding the token ingredients.
- `assume_ims_missing` The blocker is microG's lack of a full IMS/VoLTE telephony stack. — killed by Maintainer analysis that Jibe bypasses carrier IMS; IMS is a different OS layer.

**Scope that survived:**
- Implement the specific GMS provisioning glue Google Messages binds: Asterism getAsterismConsent (CompositeToken{iid,pia}) and Constellation EAP-AKA number verification
- Target recent Google Messages, locked bootloader, no root
- Define success per-carrier rather than universal
- Resolve pia-enforcement first as gate zero

**Seed for candidate topics:** Candidate topics should target: (1) the Asterism CompositeToken handler over microG's Instance ID + DroidGuard; (2) a Constellation TS43/EAP-AKA number-verification token, reusing AOSP service_entitlement; (3) an empty-pia provisioning probe to settle attestation enforcement.

**Residual uncertainties:**
- Whether a valid pia_token is enforced by the ACS
- Whether microG's Instance ID token matches the iid_token format
- Whether EAP-AKA needs SIM secrets

**Evidence this verdict lacks:**
- A live provisioning capture (accept vs 403)
- Confirmation of the iid_token format microG must match


Framing adjudication gate: complete

## Checkpoints

- `checkpoint_3df11731447b` FRAMING_ADJUDICATION (iteration 6, holds_narrowed): framing holds_narrowed  
  `checkpoints/001-FRAMING_ADJUDICATION-framing-holds-narrowed.json` — sha256 `6be708764cdee065…`
- `checkpoint_307680ded5f2` INTEREST_DIG (iteration 11, holds_narrowed): interest dig  
  `checkpoints/002-INTEREST_DIG-interest-dig.json` — sha256 `052c548bef746740…`
- `checkpoint_d42dc390de6a` INTEREST_DIG (iteration 12, holds_narrowed): deliverable standards  
  `checkpoints/003-INTEREST_DIG-deliverable-standards.json` — sha256 `8d95b761f1eb5165…`
- `checkpoint_ff67733e98b2` OPPORTUNITY (iteration 15, holds_narrowed): genesis-15-rounds  
  `checkpoints/004-OPPORTUNITY-genesis-15-rounds.json` — sha256 `607f78477b3745b8…`

## Human direction

- **[answered]** The framing survived. Which surviving thread do you want to chase now, and which source tiers and domains should the scanners weight?  
  _Context:_ Verdict holds_narrowed: The framing holds in narrowed form. The blocker is a concrete, bounded microG gap -- unimplemented Asterism/Constellation provisioning handlers -- not a full IMS stack and not necessarily an attestation wall. It is narrowed by an explicit gating risk (pia enforcement) to be resolved first, and by defining success per-carrier. Survived: microG declares Constellation/Asterism/RCS service IDs and manifest actions but implements no handler for their provisioning methods.; The infinite 'Setting up...' is the visible effect of those unimplemented provisioning handlers.. Killed: RCS on microG is impossible without defeating device attestation (SafetyNet/Play Integrity). (killed by Field evidence that RCS registers without enforced Device/Strong Integrity, plus microG already holding the token ingredients.); The blocker is microG's lack of a full IMS/VoLTE telephony stack. (killed by Maintainer analysis that Jibe bypasses carrier IMS; IMS is a different OS layer.).
  _Answer:_ Chase the implementation thread: the specific GMS provisioning glue Google Messages binds -- (1) an Asterism getAsterismConsent handler assembling CompositeToken{iid_token from microG Instance ID, pia_token from DroidGuard}, and (2) a Constellation TS43/EAP-AKA phone-number-verification token reusing AOSP frameworks/libs/service_entitlement. Resolve pia-enforcement first (empty-pia probe) as gate zero. Weight the scanners toward primary standards and living reverse-engineering signal over academic literature: GSMA RCC.14 client provisioning, GSMA TS.43 / AOSP service_entitlement, the microG GmsCore source and issue #2994 thread, and per-carrier ACS behavior. Success is defined per-carrier, not universal.
  _Weighted tiers:_ standards_and_prepublication, event_signal
  _Weighted domains:_ Android GMS/microG reverse engineering, GSMA RCS provisioning and TS43 entitlement

## Frontier scan (committed capital versus arrived literature)

**Gap:** Prepaid bounty capital and the exact reverse-engineering talent are already committed to a microG RCS fix, while no implementation has shipped and no writeup or paper documents one -- the gap between committed demand/talent and a shipped artifact is the opportunity.  
**Why it is open:** The provisioning surface is mapped and the standard side is specified, but the Google-extension token assembly plus the EAP-AKA credential path have not been integrated into microG, and the make-or-break attestation-enforcement question is untested.

| Tier | Lead/lag | Crowding | Dated | Finding |
|---|---|---|---|---|
| capital_commitment | leading | low | 2025-08 | A $14,999 pre-funded bounty (with $5000 paid in advance) is committed to a microG RCS fix before any solution exists. |
| personnel_flow | leading | low | 2025-08 | Recognized Android reverse-engineering talent has already localized RCS provisioning to the Asterism/Constellation GMS services and the CompositeToken header. |
| event_signal | concurrent | high | 2024-2025 | Apple's addition of RCS and strong North American adoption make cross-platform RCS strategically important, increasing pressure to reach it from de-Googled devices. |
| standards_and_prepublication | lagging | medium | 2020-2025 | GSMA RCC.14/TS43 fully specify the client provisioning flow and AOSP service_entitlement implements it, yet no public microG binding exists. |
| standards_and_prepublication | lagging | low | 2026 | No academic literature covers de-Googled RCS provisioning; the authoritative material is source code and telco specs, not papers. |

**Unexamined premises the crowd shares:**
- That the funder will pay for a per-carrier or recent-version-only solution.
- That mapping will convert into a merged implementation.
- That Google Messages compatibility (not generic RCS) is the required target.
- That Google follows the standard for the GMS-only steps.
- That absence of papers means the problem is unstudied rather than merely non-academic.

**Saturation:** The committed side (bounty, talent) and the lagging side (unshipped standard binding, no papers) are both well evidenced; further scanning repeats the same signals.

## Transferable hammers

**Binding constraint:** Produce the exact GMS-issued provisioning tokens (a number-verification temp token and a CompositeToken{iid,pia}) that a de-Googled device lacks, without root.  
**Vocabulary removed:** RCS, microG, Google Messages, Jibe, Asterism, Constellation

| Hammer | Home domain | Class | Replication | Citations |
|---|---|---|---|---|
| microG DroidGuard attestation emulation | microG attestation | `classic_adaptation` | replicated (2) | 50 |
| AOSP service_entitlement (TS43 EAP-AKA) | AOSP telephony entitlement | `orphaned_method` | replicated (1) | 20 |
| microG FCM Instance ID | microG push (FCM/GCM) | `classic_adaptation` | replicated (3) | 40 |

**Imaginary queries that returned nothing:**
- Searched for an existing microG RCS token synthesizer: none found
- Searched for a generic open-source token accepted by the RCS ACS: none found

**Saturation:** Three nearby hammers (DroidGuard, TS43, Instance ID) plus a far relay analogue cover the signature; further scanning repeats these.

## Candidate topics

| Topic | Seed | Crowding | Status | Kill criterion |
|---|---|---|---|---|
| Gate-zero: empty-pia provisioning probe | `falsifier` | low | promoted | The ACS rejects provisioning whenever pia is empty or DroidGuard-generated, across multiple carriers, proving an unforgeable attestation wall. |
| Implement Asterism getAsterismConsent (CompositeToken{iid,pia}) | `hammer_match` | low | promoted | microG's Instance ID or DroidGuard output is structurally unusable as the CompositeToken fields, or the ACS rejects it on origin grounds. |
| Implement Constellation number verification via AOSP TS43 | `hammer_match` | low | promoted | EAP-AKA here requires SIM secret keys microG cannot access, or Google demands a proprietary JWT path not derivable from TS43. |
| Per-carrier RCS success map | `frontier_gap` | medium | deferred | No carrier admits a correct microG implementation, i.e. carrier is not the deciding variable. |
| Verify microG Instance ID matches the iid_token format | `surviving` | low | deferred | The ACS rejects a raw microG Instance ID as the iid_token and no microG path can mint an acceptable one. |

Promotion gate: every topic has entered the feasibility gauntlet

## Interest dig (who would adopt this and what they measure)

| Actor | Class | Deduced stake | Leading commitments | Concerns |
|---|---|---|---:|---:|
| microG project & maintainers | `open_source` | Ship RCS so de-Googled users are not pushed back to SMS, without taking on an unmaintainable cat-and-mouse against Google. | 1 | 2 |
| De-Googled users / GrapheneOS community | `open_source` | Use RCS on a locked, un-rooted, de-Googled phone to stay in group chats with everyone else. | 1 | 2 |
| Google | `corporate` | Keep RCS a Google Messages differentiator and control abuse on its proprietary Jibe network. | 1 | 2 |
| Bounty funder (via BountyHub) | `capital` | Get a real, device-tested microG RCS fix for recent Google Messages. | 1 | 2 |
| GSMA (RCS Universal Profile steward) | `standards_body` | Broad, interoperable RCS adoption under the Universal Profile. | 1 | 2 |

**Premises the actors share unexamined:**
- That Google Messages is the only viable RCS path for these users
- That device attestation is the primary blocker
- That a single fix yields universal cross-carrier RCS

**Concerns no current actor values:**
- Long-term maintenance of tracking Google's provisioning changes
- What happens to users if Google later blocks the microG-origin token
- Privacy implications of routing number verification through a Google-trusted token

**Saturation:** The pivotal actors (users, funder, Google, maintainers, GSMA) are profiled with evidenced commitments; academic and funding-agency classes are absent and waived.

## Deliverable standards

| Class | Standard | Metric | Threshold | Binds |
|---|---|---|---|---|
| `binding` | A solution must complete RCS provisioning on a real device running microG and actually send and receive an RCS message. | device-tested send/receive success | at least one successful send AND receive on at least one carrier | `acceptance_test` |
| `binding` | The solution must work on a device with a locked bootloader and no root (no Magisk). | no-root, locked-bootloader compatibility | zero root or Magisk dependencies | `kill_criterion` |
| `differentiating` | The solution should support recent Google Messages versions, not only a pinned old release. | recent Google Messages version supported | current stable Google Messages | `differentiator` |
| `contestable` | Success is measured and reported per carrier, not claimed as universal. | per-carrier pass rate | at least one carrier passes, with the carrier named | `regrounding_target` |
| `contestable` | The handler must be maintainable against Google's provisioning changes, not a fragile one-shot. | maintainability under provisioning churn | no hard-coded single-version-only secrets that break silently on change | `economic_mechanism` |
| `binding` | The solution must not break existing microG functionality such as Google account login in Google Messages. | no regression in existing microG features | zero regressions in a smoke test of account + push | `acceptance_test` |

Consumption gate: 3 binding standard(s) bind no milestone acceptance test

## First-principles conceptual basis

**Verdict:** `partial` — The conceptual basis is established except for one pivotal unknown: whether the ACS enforces a valid pia_token. Provisioning reduces to number-proof plus instance-proof over tokens microG can reach; the sole hard limit is enforced attestation.  
**Fundamental support:** The gate factors into number-proof (TS43/EAP-AKA) and instance-proof (CompositeToken), both microG-reachable; microG already holds Instance ID and DroidGuard building blocks; AOSP service_entitlement is a transplantable number-verification reference  
**Fundamental limits:** A key-signed attestation is unforgeable without Google's key: if the ACS enforces it, no microG construction passes on the proprietary network; Carrier ACS behavior is outside microG's control

### Essential resources

| Resource | Classification | Necessity or non-necessity argument |
|---|---|---|
| A Google-accepted app-instance authenticity token (pia) | `contingent` | If the ACS enforces attestation, a valid pia is necessary and unforgeable without Google's key; if not, it is not required at all. |
| A phone-number-ownership proof (EAP-AKA / TS43 temporary token) | `necessary` | The ACS will not register a number without a valid number-ownership proof; this token is required on every provisioning path, independent of attestation. |

### Cross-domain analogy audit

| Source domain | Verdict | Transferable mechanism | Broken correspondence |
|---|---|---|---|
| Remote attestation emulation | `bounded` | Reuse DroidGuard to mint the pia_token field of the CompositeToken | DroidGuard targets the SafetyNet/Play Integrity API, not the Asterism composite specifically |
| Carrier service entitlement | `generative` | Transplant the AOSP TS43 flow to produce the Constellation temp token | The carrier-entitlement use case differs from RCS provisioning intent |
| Push-messaging identity | `bounded` | Use microG's Instance ID token as the iid_token half of the CompositeToken | Instance ID is for push delivery, not RCS-specific consent |
| iMessage-on-Android relays | `counter_analogy` | The relay pattern does NOT transfer: there is no de-Googled host that can legitimately register with Jibe | No de-Googled relay host exists for Jibe |

Conceptual-basis gate: complete

## Constraints and assumptions

| Kind | Statement | Present status | Redesign leverage | Source |
|---|---|---|---|---|
| Constraint | Google Messages is the only widely available RCS client, so de-Googled RCS must go through it. | still_binding | Only true-carrier-RCS numbers could be reached by an independent client. | claude-fable-5:perform_archaeology |
| Constraint | A de-Googled device cannot produce the GMS provisioning tokens Google Messages needs. | weakened | Implement the token-assembly handlers. | claude-fable-5:perform_archaeology |
| Assumption | RCS registration requires a device attestation (SafetyNet/Play Integrity) that a de-Googled device cannot pass. | weakened | If truly weakened, an empty or DroidGuard-generated pia may suffice. | claude-fable-5:perform_archaeology |
| Assumption | microG needs a full IMS/VoLTE telephony stack to make RCS work. | misunderstood | Drop IMS work; focus on the GMS provisioning glue. | claude-fable-5:perform_archaeology |

## Present-day regrounding tribunal

**Question:** Do the historical constraints on de-Googled RCS still bind today?  
**Independence:** simulated  
**Verdict:** `partial` — Three of four constraints move: attestation weakened (pending the empty-pia test), the IMS belief was a category error, and the no-tokens constraint weakened as microG's parts become assets. Only Google's backend control still binds.

| Target | Selected status | Posterior | Strongest rival |
|---|---|---:|---|
| `assume_attest` | weakened | 50% | The successes may be true-carrier-RCS numbers that never hit the proprietary attestation gate. |
| `assume_ims` | misunderstood | 50% | IMS might still matter during provisioning to detect a carrier RCS server (minor stub only). |
| `con_gms_only` | still_binding | 50% | For carrier-hosted RCS, a standards client could in principle connect, partially loosening this. |
| `con_notokens` | weakened | 50% | The held ingredients may be structurally unusable or origin-rejected by the ACS. |

## Opportunity hypotheses

- **Do nothing GMS-specific: rely only on true-carrier-RCS, so microG users get RCS only where the carrier hosts an RCS server.** (20%): Avoid the proprietary gate entirely by using standards-only RCS.
- **Implement the Asterism getAsterismConsent and Constellation number-verification handlers in microG, assembling the CompositeToken from microG's Instance ID and DroidGuard and the number token from an AOSP-style TS43 flow, sending an empty pia first.** (55%): Supply exactly the GMS provisioning glue Google Messages binds, reusing microG's existing token producers.
- **Build a microG RCS provisioning broker that fully emulates the GMS provisioning surface, so any RCS client (not just Google Messages) can register through microG.** (30%): Generalize the provisioning glue into a reusable broker decoupled from Google Messages internals.

## Opportunity tribunal

**Verdict:** `advance_portfolio` — Advance the minimal-glue hypothesis: implement the Asterism/Constellation handlers over microG's existing parts and gate on the empty-pia probe. Keep the broker (radical) and carrier-only (null) as reserves.

| Rank | Class | Hypothesis | Probability | Prediction |
|---:|---|---|---:|---|
| 1 | minimal_discontinuity | `opp_minimal` | 55% | Google Messages leaves 'Setting up' on Jibe-hosted carriers |
| 2 | radical_discontinuity | `opp_radical` | 25% | Multiple RCS clients register through microG |
| 3 | null | `opp_null` | 20% | RCS only where carrier hosts it |

## Claims and evidence

- Claim `claim_fact_stub` (fact, 85%, accepted_provisionally): microG declares the CONSTELLATION(155), RCS(189), ASTERISM(199), SERVICE_ENTITLEMENT(359) and PLAY_INTEGRITY(370) GMS service IDs and registers their manifest actions, but ships no class implementing getAsterismConsent, the Constellation phone-verification API, or an RCS provisioning service.
- Claim `claim_inf_hang` (inference, 60%, open): The infinite 'Setting up...' arises because Google Messages binds microG's Constellation/Asterism services to obtain the phone-verification temp token and the gmscore_instance_id_token, and microG's unimplemented handlers never return a usable value, so the RCS provisioning POST cannot complete.
- Claim `claim_spec_attest` (speculation, 45%, requires_evidence): A valid device attestation (Play Integrity) is probably NOT strictly required for current Google Messages RCS registration, so microG may be able to supply an empty or dummy pia_token as long as the number-verification and instance-id pieces are real.
- Claim `assume_attestation_wall` (speculation, 20%, rejected): RCS on microG is impossible without defeating device attestation (SafetyNet/Play Integrity).
- Claim `assume_ims_missing` (speculation, 15%, rejected): The RCS blocker is microG's lack of a full IMS/VoLTE telephony stack.
- Evidence `ev_gmsservice` (high, independent): microG GmsService enum declares CONSTELLATION(155, 'com.google.android.gms.constellation.service.START'), RCS(189, 'com.google.android.gms.rcs.START'), ASTERISM(199, 'com.google.android.gms.asterism.service.START'), SERVICE_ENTITLEMENT(359), PLAY_INTEGRITY_API(370), PLAY_INTEGRITY_AUTOPROTECT(371).
- Evidence `ev_manifest` (high, independent): microG play-services-core AndroidManifest.xml registers intent-filter actions for asterism.service.START, constellation.service.START, and rcs.START, so binds to these actions resolve to a microG service.
- Evidence `ev_nohandler` (medium, independent): Code search across microg/GmsCore for getAsterismConsent, RcsService, ConstellationService, IAsterism*, ts43, and service_entitlement handlers returned only the enum/manifest references and no implementing class.
- Evidence `ev_benwaffle` (medium, partially_independent): Reverse-engineering testimony: Google Messages sends header gmscore_instance_id_token = base64url(CompositeToken{ iid_token(1), pia_token(2) }); the value is produced by com.google.android.gms.asterism.IAsterismApiService.getAsterismConsent; Samsung's RCS/IMS uses the same Play-Integrity-backed token.
- Evidence `ev_phhusson` (high, partially_independent): Analysis by phhusson: Google Messages is both a standard RCS (GSMA RCC.14/Universal Profile) client and a client to Google's proprietary Jibe network; the Play Integrity gate applies on the proprietary network path, not the true-carrier-RCS path. Provisioning to the ACS uses three RCC.14 mechanisms: client_certificate_upload (2.12), client authenticity/app-attest (2.11), and EAP-AKA phone-number validation returning a temp JWT uploaded as as_temp_token (2.13, done by Google via GMS Constellation, RCC.14 C.3/D). Endpoint ts43.eas3.msg.t-mobile.com; AOSP already has the TS43 flow in frameworks/libs/service_entitlement.
- Evidence `ev_nift4` (medium, partially_independent): Testimony citing Google IssueTracker 408010447 comment 3: Google states it does not wish to open its proprietary RCS backend to third-party clients; registration to that backend requires a Firebase token, i.e. GMS integration.
- Evidence `ev_carrier` (medium, independent): Empirical testimony: on the latest pre-release microG, RCS setup completed for a Google Fi number but a T-Mobile number stayed stuck at 'Setting up', with no special steps beyond provisioning the SIM on a compatible device first.
- Evidence `ev_rcc14` (medium, partially_independent): GSMA RCC.14 (RCS Universal Profile) client provisioning: sections 2.11 client authenticity, 2.12 client certificate upload, 2.13 EAP-AKA phone-number validation returning a temporary token, and Annex C.3/D covering the token exchange the OS/GMS performs.
- Evidence `ev_ts43` (medium, independent): AOSP contains frameworks/libs/service_entitlement, an Android implementation of the TS43 service-entitlement (EAP-AKA over HTTPS) flow used for carrier entitlement and number verification.
- Evidence `ev_bounty` (high, independent): microG/GmsCore #2994 carries a $14,999 bounty (started at $5000, with $5000 confirmed paid in advance by BountyHub's founder) explicitly for making Google Messages RCS work under microG.
- Evidence `ev_apple_rcs` (medium, independent): Apple added RCS support to the iPhone Messages app, and RCS has strong North American adoption, raising RCS's importance as a cross-platform standard (as stated in the bounty framing).
- Evidence `ev_noacad` (medium, independent): No academic literature indexes de-Googled/microG RCS provisioning; the archaeology search waived OpenAlex, arXiv and Semantic Scholar as inapplicable to this closed-protocol engineering question.

## Open fatal objections

_None recorded; absence is not proof of feasibility._

## Feasibility tribunal

_No completed full-spectrum feasibility attack recorded._

## Candidate future worlds

_No competing worlds constructed._

## Adversarial solution tribunal

_No completed adversarial tribunal recorded._

## Current conditional decision

_No decision. Uncertainty remains open._

## Reserved alternatives

_None recorded._

## Revision triggers

_None recorded._

## Research milestones

_No discriminating program yet._

## Open questions

- Does the Google RCS ACS reject provisioning when the CompositeToken pia_token is empty or DroidGuard-generated?
- Does microG's FCM Instance ID token satisfy the iid_token format the Asterism CompositeToken requires?
- Does the EAP-AKA/TS43 number-verification step require SIM secret keys, or a Google-issued JWT path microG cannot replicate?

## Recent events

- 2026-08-12T19:16:35.399503+00:00 — **adjudicate_framing**: Framing tribunal (evidence prosecutor, rescue theorist, scientific falsifier, tribunal chair) on whether 'fix microG to enable Google Messages RCS' survived. Verdict: HOLDS_NARROWED. The blocker is a concrete, bounded microG gap (unimplemented Asterism/Constellation provisioning handlers), not a full IMS stack (killed) and not necessarily an attestation wall (killed as a certainty, retained as a risk). Narrowed to: implement the named GMS glue, reuse AOSP's TS43 for number verification, define success per-carrier, and resolve pia-enforcement first via an empty-pia probe. The falsifier's minority report keeps the attestation risk explicit.
- 2026-08-12T19:16:55.529636+00:00 — **answer-directive**: Directive directive_544911a63bc3 answered.
- 2026-08-12T19:19:56.920436+00:00 — **scan_frontier_signal**: Frontier scan (capital analyst, talent cartographer, standards reader, prior-art prosecutor, minority reporter). Committed side leads: a $14,999 prepaid bounty (capital) and already-arrived RE talent (phhusson/benwaffle) who have mapped RCS provisioning to Asterism/Constellation + the CompositeToken. Lagging side: GSMA RCC.14/TS43 fully specify provisioning and AOSP implements TS43, yet no microG binding has shipped and no academic literature exists. The commitment-vs-shipped gap is the opportunity; the minority report keeps pia enforcement as the structural risk.
- 2026-08-12T19:24:35.110572+00:00 — **scan_transferable_hammers**: Hammer scan (first-principles analogist, breadth cartographer, analogy prosecutor, prior-art prosecutor, resource theorist). Stripped of RCS vocabulary, the nail is 'prove device-and-number trust to a gatekeeper without root'. Three demonstrated capabilities already cover its parts -- microG DroidGuard (pia_token), AOSP TS43/service_entitlement (number-verification token), microG FCM Instance ID (iid_token) -- across classic-adaptation and orphaned-method classes, with a far analogue in iMessage-relay bridges. The bounded risk (analogy prosecutor / minority report) is origin-binding of the pia_token. microG holds two of three ingredients, so marginal build cost centers on the EAP-AKA/TS43 integration.
- 2026-08-12T19:25:30.856754+00:00 — **propose_candidate_topics**: Five candidate topics seeded from the surviving framing, the frontier gap, the matched hammers, and the live falsifier. Together they form a portfolio: a gate-zero experiment (empty-pia probe) that must run first, two implementation topics (Asterism CompositeToken handler; Constellation TS43 number-verification), a per-carrier success map, and an iid-format verification. Each names a kill criterion so a dead branch is dropped early.
- 2026-08-12T19:28:38.899971+00:00 — **dig_interest_and_concerns**: Interest dig (adoption ethnographer, capital analyst, evidence prosecutor, procurement reader, talent cartographer, minority reporter) across five actors: microG maintainers, de-Googled users, Google, the bounty funder, and GSMA. Success is measured as a device-tested fix on recent Google Messages (funder) that merges and is maintainable (maintainers) and works on a locked, un-rooted phone (users), with per-carrier variation tolerated. Google is gating only insofar as its ACS enforces attestation. The unclaimed concern: no actor owns long-term durability if Google later blocks the microG-origin token.
- 2026-08-12T19:31:08.975073+00:00 — **induce_deliverable_standards**: Standards induction (evidence prosecutor, measurement physicist, simplification advocate, minority reporter) generalizes the actors' concerns into five classified standards: BINDING -- device-tested send/receive on microG, and locked-bootloader/no-root; DIFFERENTIATING -- recent Google Messages support; CONTESTABLE -- per-carrier success reporting (defies the 'must be universal' premise) and maintainability (defies 'any working patch suffices'). Google's and GSMA's concerns are recorded as uncovered because they constrain others rather than binding the deliverable.
- 2026-08-12T19:34:39.177291+00:00 — **expand_conceptual_basis**: Conceptual-basis expansion (analogy prosecutor, breadth cartographer, first-principles analogist, fundamental-limits physicist, representation skeptic, resource theorist). Provisioning reduces to two orthogonal proofs -- number-ownership (TS43/EAP-AKA) and app-instance trust (CompositeToken{iid,pia}) -- over tokens microG can reach (Instance ID, DroidGuard) plus a transplantable AOSP TS43. The single hard limit is a key-signed attestation: if the ACS enforces pia, no microG construction passes on the proprietary network. Verdict: PARTIAL, gated on the enforcement unknown.
- 2026-08-12T19:39:49.828151+00:00 — **reground_constraints**: Regrounding tribunal (10 adversarial roles) reassesses the historical constraints. Verdict PARTIAL: the attestation belief is WEAKENED (pending an empty-pia test), the 'microG needs IMS' belief is a MISUNDERSTOOD category error, the 'de-Googled devices can't make GMS tokens' constraint is WEAKENED (microG's Instance ID/DroidGuard are now assets), while 'Google Messages is the only door' STILL BINDS. Design leverage: drop IMS, build the token-assembly handlers, and gate on the empty-pia experiment.
- 2026-08-12T19:42:57.725622+00:00 — **generate_opportunity_hypotheses**: Opportunity tribunal (12 adversarial roles) competes three hypotheses: NULL (carrier-only RCS, near-zero coverage), MINIMAL (implement the Asterism+Constellation provisioning glue over microG's Instance ID/DroidGuard/AOSP-TS43, empty pia first), and RADICAL (a reusable RCS provisioning broker). Verdict: ADVANCE the minimal-glue hypothesis, gated on the empty-pia probe; broker and carrier-only kept as reserves. All five candidate topics are dispositioned: the gate-zero probe and the two implementation topics promoted to the minimal hypothesis; per-carrier map and iid-format verification deferred.
