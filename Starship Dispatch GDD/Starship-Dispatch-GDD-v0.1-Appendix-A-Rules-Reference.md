**STARSHIP DISPATCH · GAME DESIGN DOCUMENT V0.1** 

**Appendix A — Rules Reference** 

Appendix to the Starship Dispatch Game Design Document · October 2026 

**A.1 Safety Check** 

Safety \= 60% 

\+ 30% if a crew member who counters the hazard is aboard 

\+ 5% × leader's Rank 

\+ 5% if a Bonded pair is aboard 

− 8% × danger stars (+1 star if no Pilot is aboard) 

− 15% if the crew push deeper 

Limited to 10%–95%. 

All values are starting points, tuned with the Balance Simulator (4.8). 

**Examples:** 

Okafor (Rank 3\) and Lin, 3★ ore planet, Structural hazard, no Engineer, no Pilot: 60 \+ 0 \+ 15 − 24 − 8 \= **43%**, shown on the Dispatch screen. If Okafor pushes deeper: **28%**. 

Okafor and Reyes, 4★ planet, Fauna hazard (Okafor counters it): 60 \+ 30 \+ 15 − 32 \= **73%** per hazard, or about 53% to get past both. Pushing deeper at both: 58% each, about 34% for both. 

**A.2 Actions** 

| Action  | Cargo  | Safety  | Mission  | Time for this part of the trip |
| :---- | ----- | :---- | :---- | :---- |
| Push deeper  | This hazard's share ×1.5 if passed  | −15%  | Continues  | ×1.25 |
| Proceed  | This hazard's share if passed  | —  | Continues  | ×1 |
| Abort  | Nothing from this hazard; keep what's collected | No  check | Ends now  | ×0.5 |
| Protect  *(personal)* | —  | —  | Protector takes the injury if the check fails | — |

**Disagreement:** The leader (highest Rank aboard) decides. Ties go to the Pilot, then to the crew member who has been aboard the ship longest. 

**Disobeyed:** Abort under "Bring it home", or Push deeper under "Nobody gets hurt". 

**A.3 Failure, Injury and Death** 

**Failed check:** This hazard's share is lost. One crew member is injured, at random unless protected. The mission ends, and the shuttle returns with the cargo collected before this hazard. 

**Injury:** 2 hours of ship time, or 1h / 30 min with Medbay. Recovery starts when the shuttle returns. **Death (4–5**★ **only):** 25% chance that the injured crew member dies, or 12.5% with a Medic aboard.  
**A.4 Relationships** 

Each crew member has a score from −3 to \+3 toward every other crew member, starting at 0\. Changes apply when the shuttle returns. 

| Event  | Change |
| :---- | :---- |
| Successful mission together  | \+1 |
| Protected by them  | \+2 toward the protector |
| Overruled by them  | −1 toward the leader (−2 with Void Insomnia) |
| Injured after they pushed deeper and I didn't  | −1 toward them |
| Each jump  | Every negative score moves 1 step toward 0 |

**Bonded:** both scores are \+2 or higher. 

**Distrust:** either score is −2 or lower. They refuse to fly together. 

**A.5 Crew Rules: Allowed Actions and Fallback Votes** 

**Allowed actions by trait** (used with and without AI): 

| Trait  | Allowed actions  | Usual choice (fallback vote) |
| ----- | :---- | :---- |
| Reckless  | Push deeper, Proceed  | Push deeper |
| Cautious  | Proceed, Abort  | Abort on 3★+ planets or after an injury this mission; otherwise Proceed |
| Greedy  | Push deeper, Proceed  | Push deeper on Ore planets, and on Fuel planets when fuel is below the next jump cost; otherwise Proceed |
| Loyal  | "Bring it home": Push deeper, Proceed. "Nobody gets hurt": Proceed, Abort. "Your call": all three | Push deeper / Abort on 3★+, otherwise Proceed / Proceed. Protects any Bonded crewmate aboard |

When a strong memory applies (A.7), **all actions are allowed.** 

**Memory-aware fallback votes** (used without AI, replacing the usual choice when the memory applies): 

| Strong memory  | Fallback vote |
| :---- | :---- |
| CREWMATE\_DIED\_AFTER\_MY\_VOTE  | Abort, and protect the lowest-ranked crewmate aboard |
| HURT\_BY\_CREWMATE\_PUSH  | Abort if that crewmate usually pushes deeper, otherwise Proceed; never protect them |
| MY\_DISOBEDIENCE\_HURT\_CREWMATE  | Follow the order: Push deeper under "Bring it home", Abort under "Nobody gets hurt" on 3★+ planets, otherwise Proceed |
| HURT\_CREWMATE\_WHILE\_AFFECTED *(Rift)* | Protect that crewmate |

No one protects a crewmate they distrust. In the Rift Expansion, an alien condition replaces the trait's allowed actions while it lasts.

Starship Dispatch · Game Design Document v0.1 2 / 4   
**A.6 Hazard Selection Rules** 

For each sector (and each Deep Scan), the rules pick each planet's hazards from those valid for its danger level: 

1\. No hazard appears twice in the same sector. 

2\. If any living crew member has a strong memory, at least one planet's first hazard matches that memory's hazard category. 

3\. If any crew member is injured or in a Distrust pair, at least one planet's first hazard is countered by that crew member's class. 

4\. All other hazards are random. 

**A.7 Memory Types** 

| Type  | Strength  | Recorded when  | Applies when  (strong only) |
| ----- | ----- | :---- | :---- |
| CREWMATE\_DIED\_AFTER\_MY\_VOTE  | Strong  | A crewmate died at a hazard where I voted Push deeper | Any 4–5★ planet with a crewmate aboard |
| HURT\_BY\_CREWMATE\_PUSH  | Strong  | I was injured after a crewmate pushed deeper and I didn't | That crewmate is  aboard |
| MY\_DISOBEDIENCE\_HURT\_CREWMATE  | Strong  | I disobeyed the order and a crewmate was injured at that hazard | The order is not "Your call" |
| HURT\_CREWMATE\_WHILE\_AFFECTED *(Rift)* | Strong  | A crewmate was injured at a hazard where I voted under an alien condition | That crewmate is  aboard |
| INJURED\_AT\_HAZARD  | Normal  | I was injured (any other case)  | — |
| OVERRULED\_BY  | Normal  | The leader's vote was followed instead of mine | — |
| BIG\_HAUL  | Normal  | The mission returned at least 1.5× the listed reward of the hazards passed, on a 4–5★ planet | — |
| PROTECTED\_BY  | Normal  | A crewmate took an injury for me  | — |

**Fading:** a strong memory stays strong through the sector where it formed and the next sector, then becomes normal. 

**Limit:** each crew member keeps 5 memories. When a new memory arrives and the list is full, the oldest normal memory is removed. If all 5 are strong, the oldest strong memory is removed. 

**A.8 Cargo and Mission Return Time** 

Share per hazard \= listed reward ÷ number of hazards (rounded down) 

Cargo \= sum of shares passed (×1.5 for each share passed with Push deeper) Time per hazard \= planned duration ÷ number of hazards   
Return time \= sum of time for each hazard reached 

(×1.25 if pushed, ×0.5 if aborted) 

The mission ends after an Abort, a failed check, or the last hazard.

Starship Dispatch · Game Design Document v0.1 3 / 4   
**Examples:** 

| Planet  | What happened  | Cargo  | Return time |
| :---- | :---- | :---- | :---- |
| 4★ fuel (110, 60 min)  | Aborted at the first hazard  | 0  | 30 × 0.5 \= **15 min** |
| 3★ ore (105, 40 min)  | Pushed deeper at the first hazard and failed  | 0  | 20 × 1.25 \= **25 min** |
| 3★ fuel (70, 40 min)  | Proceeded past both hazards  | 35 \+ 35 \= **70**  | **40 min** |
| 3★ fuel (70, 40 min)  | Pushed deeper past both hazards  | 52 \+ 52 \= **104**  | 25 \+ 25 \= **50 min** |
| 1★ fuel (20, 10 min)  | Pushed deeper and passed  | **30**  | **12.5 min** |

Results are revealed on schedule. The Bridge countdown changes to the real return time at the moment the crew turn back (halfway through the actual trip), not at launch. 

**A.9 Ship Time, Planets and Recall** 

**Ship time** runs while at least one shuttle is out. Deep Scan (+1h) and Rest (until the next crew member recovers) advance it instantly. 

**Tutorial:** the first 2 missions don't advance the storm. 

**Planet generation:** each sector's first 4 planets include at least 2 fuel planets, whose combined listed fuel is at least 1.2× the next jump cost. Each Deep Scan reveals 2 planets, at least one of them fuel. **Depletion:** each planet can be visited once; a planet with a shuttle on the way can't be chosen again. **Storm warning:** if a mission's longest possible return time (every hazard pushed) is later than the storm's arrival, the Dispatch screen warns before launch. 

**Recall:** the shuttle keeps the cargo from hazards already finished, discards the rest of its sealed result, and returns within 10 minutes (or at its original return time, if sooner). 

**Jump:** needs every shuttle home and enough fuel. Leftover fuel and ore carry over; unvisited planets are left behind.

Starship Dispatch · Game Design Document v0.1 4 / 4 