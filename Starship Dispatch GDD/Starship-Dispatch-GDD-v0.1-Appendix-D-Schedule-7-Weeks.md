**STARSHIP DISPATCH · GAME DESIGN DOCUMENT V0.1** 

**Appendix D — Schedule (7 Weeks)** 

Appendix to the Starship Dispatch Game Design Document · October 2026 

| Week  | Work  | Milestone |
| ----- | :---- | :---- |
| 1 ✔  | GDD  | This document |
| 2  | Shared rules module \+ tests (cargo shares, mission time, ship time, depletion, Deep Scan, Rest, recall, allowed actions, memory-aware rules); Bridge, Scan, Dispatch, Report and Crew screens with sped-up timers | **Rules version playable start to finish, no AI** |
| 3  | Ktor \+ SQLite backend; AI pipeline (4.6) with call logging; Crew Agent. **Playable slice:** 4 crew, a few planets, sped-up timers, one seeded strong memory, Crew Log; slice test with 3–5 players | **Players notice the change,  understand why, and change their next dispatch** (4.7) |
| 4  | Paired prompt tests; tune the Crew Agent; decide on the escalation step if needed | **Crew Agent passes all tests** |
| 5  | Full content (5 sectors, events, upgrades, recruits); Balance Simulator with the metrics in 4.8; tuning | Simulator targets met |
| 6  | Notifications, "returning early" alerts, storm warnings, polish; full playtest with 5 people | Feature complete |
| 7  | Fixes from playtest; buffer; final submission. Narrator, then Rift Expansion, only if everything else is finished | Submitted |

**If behind schedule, cut in this order:** 

1\. Rift Expansion (stretch) 

2\. Narrator agent (keep templates) 

3\. Notifications 

4\. Recruits (Kade, Mira) 

5\. Level 2 upgrades 

**Never cut:** Crew Agents, the memory system and memory-aware fallback rules, the Crew Log, the AI pipeline checks and logging, the prompt tests, the ship-time storm, and win/loss.