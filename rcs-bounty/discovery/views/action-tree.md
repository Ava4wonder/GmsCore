# Action tree — main

| Action | Branch | Operator | Execution | Scientific outcome | Why |
|---|---|---|---|---|---|
| action_469b5d10b5e0 | main | note | completed | not evaluated | Establish the campaign plan and hypothesis under test before acting. |
| action_11bdf4d8c159 | main | shell | failed | not evaluated | Obtain the real microG GmsCore source at HEAD to verify, not from memory, that the RCS provisioning services are declared but unimplemented. |
| action_882fc20c1697 | main | shell | completed | not evaluated | Obtain the real microG GmsCore source at HEAD to verify, not from memory, that the RCS provisioning services are declared but unimplemented. |
| action_d317d99350a0 | main | shell | completed | not evaluated | Verify against real cloned source that microG declares the Constellation/Asterism/RCS/ServiceEntitlement/PlayIntegrity GMS service IDs. |
| action_d0e7ba516baf | main | shell | completed | not evaluated | Confirm the absence of any handler implementing the RCS provisioning methods (empty result = unimplemented stub). |
| action_897be625d619 | main | shell | completed | not evaluated | Confirm microG already ships DroidGuard (pia_token source) and Instance ID (iid_token source), the two ingredients the Asterism CompositeToken needs. |
| action_7932efb9373a | main | finding | failed | not evaluated | Record the source-verified core finding of the campaign. |
| action_ffd7439c25f9 | main | finding | completed | not evaluated | Record the source-verified core finding of the campaign. |
| action_e7fc3ff05dd2 | main | shell | completed | not evaluated | Confirm microG ships no AIDL interface for constellation/asterism/rcs (empty = the bind returns no usable interface, explaining the indefinite 'Setting up'). |
| action_fc6200d8c7c9 | main | finding | completed | not evaluated | Pin the failure mechanism and the implementation pattern to real source. |
| action_68c452eee6ca | main | experiment | failed | not evaluated | Preregister the central discriminating experiment before building the probe. |
| action_eb18ae9095bb | main | fetch | completed | not evaluated | Record the primary-source bounty issue (RCC.14 provisioning mapping, CompositeToken structure) in the discovery ledger. |
| action_5ce81e6bf197 | main | experiment | completed | not evaluated | Preregister the central discriminating experiment before building the probe. |
| action_52d1b612611e | main | shell | completed | not evaluated | Reproduce the gmscore_instance_id_token = base64url(CompositeToken{iid,pia}) wire format and confirm the empty-pia variant omits field 2 (the gate-zero probe). |
| action_465af0809400 | main | replicate | completed | not evaluated | Independently re-run the token encoder to confirm the wire format is deterministic before calling it a strong result. |
| action_f455ef1070df | main | shell | completed | not evaluated | Hash the token-encoder artifact so a strong finding can cite it by content. |
| action_60c858e9269e | main | finding | completed | not evaluated | Record the reproduced+replicated encoding result. |
| action_6116ec291473 | main | shell | completed | not evaluated | Record the concrete deliverable artifacts produced (handler, AIDL, designs, probe, plan). |
| action_98dea6bbbbc5 | main | shell | completed | not evaluated | Content-address all deliverables so findings can cite them. |
| action_4d0d4768a0e2 | main | survey | completed | not evaluated | Enumerate current GitHub repos implementing/mirroring the TS.43 EAP-AKA service-entitlement flow (the transplantable number-verification reference), rather than relying on memory. |
| action_521b16f52167 | main | note | completed | not evaluated | Record the Asterism design decision and its residual unknowns. |
| action_b95b838921af | main | note | completed | not evaluated | Record the Constellation design and the SIM-vs-JWT credential fork. |
| action_5ce0a12af7ba | main | experiment | completed | not evaluated | Preregister the AIDL-confirmation step so the on-device work has a falsifiable target. |
| action_02a9d9bc1164 | main | shell | denied | not evaluated | Emit the exact empty-pia header payload (gate-zero) the Asterism handler would return with PIA_ENABLED=false. |
| action_59a73d838115 | main | finding | completed | not evaluated | Record that the gate-zero payload is ready to test. |
| action_59e029063801 | main | note | completed | not evaluated | Enumerate the residual risks that gate the on-device work. |
| action_c423305422c0 | main | shell | completed | not evaluated | Emit the enforced-pia header variant (PIA_ENABLED=true) for the case where the gate-zero probe shows attestation is required. |
| action_4c38554ed46a | main | experiment | completed | not evaluated | Close the central experiment with an honest, non-overclaiming outcome. |
| action_3590e2a15d7a | main | revise_belief | failed | not evaluated | Update the central belief to reflect first-hand source confirmation. |
| action_ef1fcd46b8f1 | main | revise_belief | completed | not evaluated | Update the central belief to reflect first-hand source confirmation. |
| action_ab332d18a62c | main | finding | completed | not evaluated | Record that the implementation plan is complete and buildable. |
| action_ab6c32045157 | main | note | completed | not evaluated | Specify how success is measured and reported. |
| action_d38c5558f8f4 | main | finding | completed | not evaluated | State the campaign's overall, non-overclaiming conclusion. |
| action_03aa84ba4e9f | main | note | completed | not evaluated | Summarize deliverables and the remaining on-device work for handoff. |
| action_0e49597c923d | main | shell | completed | not evaluated | Deterministic (exit-0) confirmation that microG declares the services but implements zero handler files -- the campaign's core fact, reproducibly. |
