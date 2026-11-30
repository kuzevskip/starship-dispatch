# Stress Test — Consolidated Findings

**Document reviewed:** Starship Dispatch GDD v0.1 (main document + Appendices A–E), exactly as submitted.
**Method:** Six Claude subagents, run in parallel from Claude Code. Each reviewed the full document from one perspective and reported up to 10 findings in a fixed table format, plus the design choices it thought were strong. The raw reports are in this folder (`report-1` to `report-6`).

| # | Agent | Perspective |
|---|---|---|
| 1 | Exploit Hunter | The optimizer: rules that can be gamed, bypassed or broken |
| 2 | Narrative Consistency | Contradictions between fiction, character motivation and mechanics |
| 3 | Pacing & Flow | Challenge escalation, reward timing, downtime, frustration |
| 4 | The Explorer | Synthetic player: edge cases and undefined outcomes |
| 5 | The Casual Player | Synthetic player: confusion, overload, missed moments |
| 6 | Scope & Clarity Auditor | Course stress areas: scope creep, agent output formats, missing mechanics |

**Raw findings:** 60 (26 High, 29 Medium, 5 Low). Merging duplicates gives **36 issues**, listed below. Status shows the author's decision on each issue (30 accepted, 3 partly accepted, 3 rejected).

Recommendation key: **Accept** = fix as suggested (or close to it). **Partial** = fix part of it, or a simpler version. **Decide** = a real trade-off the author should choose. **Reject** = deliberately not changed, with a reason.

---

## Tier 1 — Grading-critical (course red flags and instructor feedback)

| ID | Issue | Raised by | Severity | Recommendation | Status |
|---|---|---|---|---|---|
| T1 | **7 agent types trigger the "5+ agent types" red flag** (Crew Agent, Narrator, Planner, Implementer, Tester, Prompt Evaluator, Balance Simulator), and the document never acknowledges it. "Each crew member is a separate agent" invites an even higher count. | SC-2, SC-10 | High | **Decide:** consolidate to 4 types (Crew Agent + 3 dev agents); Narrator → Future Ideas; planning done by the developer. Say "one agent type, one call per crew member". || Accepted: 4 types (Crew Agent, Builder, Evaluator, Balance Simulator); Narrator cut |
| T2 | **Agents are described by role, not by output and format.** No dev agent states its input, output artifact, format or done criterion. Narrator has no schema. Balance Simulator names both an agent and a script. | SC-1, SC-10 | High | **Accept:** give every agent Input → Output → Format → Done when, like the Crew Agent already has. || Accepted |
| T3 | **Dev agents are hard to find** (one small table at the end of 4.2, p. 17). Missing from Contents, At a Glance, 1.6, 3.1 and the schedule. Matches the instructor's feedback. | SC-3 | High | **Accept:** own numbered section, At a Glance row, an "Agent used" column in the schedule. || Accepted |
| T4 | **Scale projections can be misread.** "Daily players" header with a "one player, per month" row; 1 run/day is an unlabeled worst case; $57,600/month and 1,700 requests/min read like a launch plan. Matches the instructor's feedback. | SC-4 | High | **Accept:** capstone cost first; label projections "Illustrative — only if released"; state assumptions first; separate the Sonnet scenario. || Accepted |
| T5 | **Weeks 2–3 hold about 3 weeks of solo work**, and the slice test runs before prompt tests, so a failure can't be traced to design or prompt. | SC-5 | High | **Accept:** rebalance; run the slice test on the rules version (its memory-aware fallback reproduces the reversal every time); Week 2 milestone becomes "2-sector loop playable". || Accepted |
| T6 | **The cut list frees little scheduled time.** No hosting/distribution task, solo capacity never stated, no minimum submittable build. Notifications are #3 to cut although casual pacing depends on them. | SC-6, CP-9, PF-10 | High | **Accept:** state capacity; add deploy/distribution; add earlier cuts; define a minimum build; basic "shuttle home" notification moves to never-cut. || Accepted |

## Tier 2 — Logic bugs around the defining moment

| ID | Issue | Raised by | Severity | Recommendation | Status |
|---|---|---|---|---|---|
| T7 | **Guilt memories and "Disobeyed" come from a crew member's own vote, not from what the crew actually did.** An overruled Cautious crew member can get MY_DISOBEDIENCE_HURT_CREWMATE and then push deeper — the opposite of what being overruled should teach. | EX-3, NC-1 | High | **Accept:** guilt memories go to the leader and to voters who matched the decision; overruled voters get an "I warned them" memory; Disobeyed only when the disobedient action was carried out. || Accepted |
| T8 | **"Protect" does nothing on an Abort, and the protected crewmate loses trust in the protector** (B.5: Vasquez −1 toward Okafor). The defining moment slowly pushes the crew toward Distrust of Okafor. | NC-2, EX-5, CP-1, PF-9 | High | **Accept:** a leader who aborts to protect someone earns "Shielded" (+1, no overruled penalty); define protector resolution (one injury moved; highest rank wins ties). || Accepted ("shielded") |
| T9 | **A strong memory unlocks every action, not just the one it justifies.** Allows strange votes and an exploit to create an "obedient" Rank 3 leader on purpose. | NC-4, EH-8 | Medium | **Accept:** each strong memory unlocks only its listed actions. || Accepted |
| T10 | **Memory fading is described three ways, and the reversal arrives too late to ever fade on screen** (a Sector 3 memory is strong through Sector 4; Sector 5 ends the run). | NC-3, CP-3 | High | **Accept:** one wording everywhere; move the example earlier so the reversal and the fade are both playable. || Accepted |
| T11 | **HURT_BY_CREWMATE_PUSH cancels itself:** the same event creates Distrust, so the two never fly together while the memory is strong. | EH-10, PF-1 | Medium | **Accept:** its strong window starts when Distrust eases, or its effect *is* the refusal to fly. || Accepted (now a normal memory) |
| T12 | **Hazard selection plants the wrong trigger:** it guarantees a matching hazard category, but strong memories apply by star level or by crewmate, not by category. | NC-5, CP-3 | Medium | **Accept:** plant each memory's real trigger (e.g. a 4–5★ planet for CREWMATE_DIED). || Accepted |

## Tier 3 — The defining moment's frequency and visibility

| ID | Issue | Raised by | Severity | Recommendation | Status |
|---|---|---|---|---|---|
| T13 | **The defining moment is rare and late:** about 1 in 5 runs, mostly in Sector 3–4 on day 2. Optimal play avoids the 4–5★ planets where it can happen. | PF-1, EH-1, CP-3 | High | **Decide:** seed one strong memory at the start of every run (a backstory), and make high-star planets worth the risk (see T24). || Accepted: Okafor's backstory memory |
| T14 | **The moment isn't legible.** The report shows a failed mission and a Disobeyed tag; the memory's formation (the death) happens off-screen on the Crew screen that casual players skip. | CP-1, CP-2 | High | **Accept:** after the fact, mark the vote "acted against type: remembers Reyes"; add a death beat and "Okafor will remember this" when the memory forms. || Accepted |
| T15 | **The moment can feel like a penalty:** Okafor's abort uses up the planet for no fuel. | PF-9 | Medium | **Accept:** a planet aborted at its first hazard stays available, so the reversal leads to a follow-up decision ("who finishes it?"). || Accepted |

## Tier 4 — Undefined rules and softlocks

| ID | Issue | Raised by | Severity | Recommendation | Status |
|---|---|---|---|---|---|
| T16 | **Crew size per shuttle is never defined**, nor solo-flight rules. All-crew shuttles could dominate, or bans on solo flights could softlock a run. | EX-1, SC-7, EH-5, NC-6 | High | **Accept:** 1–3 crew per shuttle; solo flights allowed (they lead themselves, can't protect, no relationship changes). || Accepted (1–3 crew; solo rules) |
| T17 | **Softlocks:** a crew with no legal pairing and too little fuel can't launch, jump or lose; repeated Deep Scans run out of hazards. | EH-3, EH-4, EX-6, SC-8 | High | **Accept:** hazards may repeat once the pool is used; Distrust also eases with ship time; solo flights (T16) remove the no-legal-crew case. || Accepted |
| T18 | **Rest and Deep Scan while shuttles are out** make the two clocks drift and can end a run instantly, even while the player is away. | EX-2, SC-9, CP-5 | High | **Accept:** both only when every shuttle is home; buttons show their storm cost; any action that would let the storm reach the ship asks for confirmation. || Accepted (confirmation instead of blocking) |
| T19 | **Recall can erase a failure that already happened**, and the doc never says when each hazard happens during a trip. | EH-2, EX-4 | High | **Accept:** each hazard resolves at a fixed point in the trip; resolved consequences always apply; recall return time is at least the abort time. || Accepted |
| T20 | **Tutorial gaps:** only mission 1 is scripted; the second can be used for free resources; the scripted mission can fail (52%); the hook never appears. | EH-6, PF-5 | Medium | **Accept:** two scripted missions on fixed planets outside Sector 1's four, guaranteed outcomes, other actions locked; mission 2 shows a memory line. || Accepted |
| T21 | **Only 1 of 6 sector events is written;** Mira has no way to join; the example event names Reyes (dead in the storyline) and has a Loyal crew member object to orders. | EX-7, NC-9, SC-9 | Medium | **Accept:** list all 6 events (one line each, with conditions) in Appendix A; fix the example. || Accepted (all 6 events in A.10) |
| T22 | **Small rule gaps:** Loyal has no default under "Your call"; Cautious's "after an injury this mission" can never trigger; Opportunity hazards are undefined and the deadliest; no star range per sector or hazard-by-danger table. | EX-8, NC-6, EX-9, SC-8, PF-2 | Medium | **Accept:** fill each gap in Appendix A. || Accepted |

## Tier 5 — Balance and pacing (starting values for the simulator)

| ID | Issue | Raised by | Severity | Recommendation | Status |
|---|---|---|---|---|---|
| T23 | **Failure is the default and early deaths decide runs:** many needed planets pass 30–55% per hazard; Sector 1 can contain 4★ planets with death risk. | PF-4, PF-2 | High | **Accept:** base safety ~70%; star caps by sector (deaths possible from Sector 2); guaranteed recruit event when crew drops below 4. Final values from the simulator. || Accepted |
| T24 | **Low-star planets dominate** (more fuel per minute and no death risk), so optimal play avoids the planets where the key moment happens. | EH-1 | High | **Accept:** reward per minute rises with stars. || Accepted |
| T25 | **Relationships spiral down** (overrules cancel successes; Distrust only eases on a jump), while two fixed "both push / both proceed" pairs Bond permanently. | PF-3, EH-9 | High | **Accept:** overrule penalty at most once per mission and only if the leader's call failed; Distrust eases with ship time; positive scores also move toward 0 at each jump. || Accepted |
| T26 | **Storm pressure is weak for good play and arrives late;** the storm-tracking beacon is too strong on short missions. | PF-6, EH-7 | Medium | **Partial:** storm starts 1.5 sectors behind; beacon capped at half the mission's planned duration; final values from the simulator. || Partial: starting values; final from simulator |
| T27 | **Upgrades arrive late; Level 2 and late ore are dead content.** | PF-7 | Medium | **Accept:** cheaper Level 1 upgrades; remove Level 2 (it was already on the cut list — this also reduces scope). || Partial: one level, cheaper; ore trade via event E5 |
| T28 | **Few real decisions per session:** rank fixes the leader (Okafor always leads, Lin never does), so orders and most votes rarely matter. | PF-8, NC-6 | Medium | **Decide:** bring the player-chosen leader into scope (one extra field), or keep rank-based leadership. || Accepted: player chooses the leader |
| T29 | **Nothing carries over after a lost run** of 1–3 days. | CP-6 | High | **Decide:** keep a Crew Log archive across runs (no gameplay bonus), add a small bonus, or leave as is. || Rejected: meta-progression beyond a 6-week solo build; Crew Log ends every run |

## Tier 6 — Clarity, UX and narrative polish

| ID | Issue | Raised by | Severity | Recommendation | Status |
|---|---|---|---|---|---|
| T30 | **Safety % is unclear** (first hazard only, unclear whether it assumes a push) and death risk is never shown. | CP-4 | High | **Accept:** show the likely action's safety plus a whole-mission risk label ("Risky: 2 hazards, crew can die"). || Accepted |
| T31 | **Too much to track; ship-time timers look frozen while away; the storm shows one deadline in two units.** | CP-7, CP-8 | Medium | **Accept:** one-line tips introduced over Sectors 1–2; "heals while shuttles are out" labels; storm shown as one value. || Partial: relationship states and timer labels; onboarding tips left to the build |
| T32 | **Jump sessions run past 10 minutes.** | CP-10 | Low | **Accept:** one guided post-jump sequence (event → scan → dispatch). || Rejected: UI polish for the build phase |
| T33 | **Greedy and Reckless play almost the same.** | NC-7 | Medium | **Accept:** Greedy pushes only on 3★+ planets or Opportunity hazards. || Accepted |
| T34 | **The storm waiting while no shuttles are out has no in-world reason.** | NC-10 | Low | **Accept:** the storm tracks energy use — shuttle drives, scans and Medbay cycles — so a powered-down ship is hard to find. || Accepted |
| T35 | **Errors in examples:** the Sector 3 scene contradicts the rules (Reyes leads and they'd proceed); B.2 says 175 fuel to jump from Sector 4 (should be 200). Also found while rebuilding the files: the PDF's core-loop text points to 2.9 instead of 2.10. | NC-8, own check | Medium | **Accept:** fix all three. || Accepted |
| T36 | **Rift details are undefined** (trigger, fading inside the Rift, Medbay time, the 200-fuel rule). | EX-10 | Low | **Partial:** define the trigger and treat the Rift as Sector 4 for fading; it's a stretch goal. || Rejected: the Rift Expansion moved to the wishlist (Appendix E) |

---

## What the crew agreed is strong

- **Ship time protects casual players** (Casual Player, Pacing & Flow, Exploit Hunter): the storm only moves while shuttles are out, so sessions and overnight gaps are never punished, and there are no idle-farming tricks.
- **Rules-first design** (Scope Auditor, Explorer, Narrative): the allowed-action lists keep crew behaviour learnable; the rules version is the first playable build, the outage fallback and the simulator's engine; the "world, not a game loop" red flag is not triggered.
- **The Crew Agent is already specified the way the rubric wants every agent to be** (Scope Auditor): input contract, per-call schema, failure path at every stage, numeric pass marks.
- **Okafor's arc is supported by the rules** (Narrative): as the only Rank 3 he really does lead every shuttle he's on, and his fear only switches on where death is possible.
- **Results revealed on return, with the "returning early" alert** (Explorer, Pacing & Flow): turns waiting into anticipation.
- **Push deeper is close to break-even** (Exploit Hunter): no leader trait is a free win.
