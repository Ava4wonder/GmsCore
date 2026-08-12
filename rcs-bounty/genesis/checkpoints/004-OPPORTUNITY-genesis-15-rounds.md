# Genesis checkpoint: microG RCS for Google Messages

**Label:** genesis-15-rounds  
**Phase:** OPPORTUNITY  
**Iteration:** 15  
**Captured:** 2026-08-12T19:43:13.849018+00:00

## Framing verdict

**Status:** `holds_narrowed`

The framing holds in narrowed form. The blocker is a concrete, bounded microG gap -- unimplemented Asterism/Constellation provisioning handlers -- not a full IMS stack and not necessarily an attestation wall. It is narrowed by an explicit gating risk (pia enforcement) to be resolved first, and by defining success per-carrier.

### Surviving claims

- `claim_fact_stub` microG declares Constellation/Asterism/RCS service IDs and manifest actions but implements no handler for their provisioning methods.
- `claim_inf_hang` The infinite 'Setting up...' is the visible effect of those unimplemented provisioning handlers.

### Killed claims

- `assume_attestation_wall` RCS on microG is impossible without defeating device attestation (SafetyNet/Play Integrity). — killed by Field evidence that RCS registers without enforced Device/Strong Integrity, plus microG already holding the token ingredients.
- `assume_ims_missing` The blocker is microG's lack of a full IMS/VoLTE telephony stack. — killed by Maintainer analysis that Jibe bypasses carrier IMS; IMS is a different OS layer.

### Scope that survived

- Implement the specific GMS provisioning glue Google Messages binds: Asterism getAsterismConsent (CompositeToken{iid,pia}) and Constellation EAP-AKA number verification
- Target recent Google Messages, locked bootloader, no root
- Define success per-carrier rather than universal
- Resolve pia-enforcement first as gate zero

### Seed for candidate topics

Candidate topics should target: (1) the Asterism CompositeToken handler over microG's Instance ID + DroidGuard; (2) a Constellation TS43/EAP-AKA number-verification token, reusing AOSP service_entitlement; (3) an empty-pia provisioning probe to settle attestation enforcement.

### Residual uncertainties

- Whether a valid pia_token is enforced by the ACS
- Whether microG's Instance ID token matches the iid_token format
- Whether EAP-AKA needs SIM secrets

### Evidence this verdict lacks

- A live provisioning capture (accept vs 403)
- Confirmation of the iid_token format microG must match

## Frozen record counts

- decision_points: 4
- constraints: 2
- assumptions: 2
- observables: 10
- archaeology_searches: 1
- causal_hypotheses: 2
- contradictions: 1
- socratic_inquiries: 3
- progressive_elenchus_sessions: 1
- framing_adjudications: 1
- checkpoints: 3
- human_directives: 1
- frontier_scans: 1
- hammer_scans: 1
- candidate_topics: 5
- interest_digs: 1
- standards_inductions: 1
- deliverable_standards: 6
- breadth_searches: 1
- first_principles_models: 1
- resource_models: 2
- analogy_maps: 4
- conceptual_basis_sessions: 1
- regrounding_sessions: 1
- opportunity_hypotheses: 3
- opportunity_sessions: 1
- claims: 5
- evidence: 12
- open_questions: 3
