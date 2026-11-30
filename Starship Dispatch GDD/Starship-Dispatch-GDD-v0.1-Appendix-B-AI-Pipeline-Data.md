**STARSHIP DISPATCH · GAME DESIGN DOCUMENT V0.1** 

**Appendix B — AI Pipeline Data** 

Appendix to the Starship Dispatch Game Design Document · October 2026 

**B.1 Crew Agent Input Contract** 

Everything the Crew Agent receives for one vote:

| Field  | Contents  | Why the agent needs it |
| :---- | :---- | :---- |
| crewMember  | Name, class, trait, rank  | Who they are |
| isLeader  | Whether their vote decides  | A leader's choice carries more weight |
| memories  | All 5: type, strength, whether it applies now, sector, hazard, crewmate, when a strong memory fades | Their history |
| aboard  | Each crewmate: name, class, trait, rank, and this crew member's relationship score toward them | Who they're with; whether to  protect someone |
| planet  | Resource type (fuel or ore), danger, planned duration  | Greed and risk |
| hazard  | Name, category, its number (1 of 2), whether a counter class is aboard | The situation |
| missionSoFar  | Cargo collected, earlier hazards and their results, injuries this mission | A Cautious crew member aborts after an injury |
| order  | The Captain's Order  | Obedience |
| ship  | Fuel, fuel needed for the next jump, storm distance in sectors and ship hours | Urgency |
| allowedActions  | The actions the rules allow for this vote  | Limits the choice; also used to build the output schema |
| condition *(Rift  only)* | An active alien condition, if any  | Explains strange behavior |

**B.2 Example Input (Stage 4\)** 

{ 

"crewMember": { "name": "Okafor", "class": "Soldier", "trait": "Reckless", "rank": 3 }, "isLeader": true, 

"memories": \[ 

{ "type": "CREWMATE\_DIED\_AFTER\_MY\_VOTE", "strength": "strong", "appliesNow": true, "sector": 3, "hazard": "Swarm nest", "crewmate": "Reyes", "strongThroughSector": 4 }, { "type": "BIG\_HAUL", "strength": "normal", "appliesNow": false, "sector": 2 } \], 

"aboard": \[ 

{ "name": "Vasquez", "class": "Engineer", "trait": "Greedy", "rank": 2, "myRelationship": 1 } \], 

"planet": { "resource": "fuel", "danger": 4, "plannedMinutes": 60 }, 

"hazard": { "name": "Radiation spike", "category": "Environmental", "number": 1, "of": 2, "counterAboard": false }, 

"missionSoFar": { "cargo": 0, "earlierHazards": \[\], "injuries": \[\] }, 

"order": "BRING\_IT\_HOME",   
"ship": { "fuel": 120, "fuelNeededToJump": 175, "stormSectorsAway": 1, "stormShipHours": 2.5 }, "allowedActions": \["push\_deeper", "proceed", "abort"\] 

} 

Okafor is Reckless, so normally only push\_deeper and proceed would be allowed. His strong memory applies (a 4★ planet with a crewmate aboard), so abort is allowed too. 

**B.3 Output Schema (Stage 4\)** 

Enforced by the API's structured output. The action list is built for each call from allowedActions . 

{ 

"type": "object", 

"properties": { 

"action": { "type": "string", "enum": \["push\_deeper", "proceed", "abort"\] }, "protect": { "type": \["string", "null"\] }, 

"reason": { "type": "string" } 

}, 

"required": \["action", "protect", "reason"\], 

"additionalProperties": false   
} 

**B.4 Crew Agent Reply (Stage 5\)** 

{ "action": "abort", "protect": "Vasquez", "reason": "Not losing another one. Not like Reyes." }

Starship Dispatch · Game Design Document v0.1 2 / 3   
**B.5 Mission Report Sent to the App (Stage 11, Abbreviated)** 

{ 

"missionId": "m-0412", 

"returnedEarly": true, 

"minutesAway": 15, 

"hazards": \[{ 

"name": "Radiation spike", 

"votes": \[ 

{ "crew": "Vasquez", "action": "push\_deeper", "quote": "We need every drop." }, { "crew": "Okafor", "action": "abort", "protect": "Vasquez", 

"quote": "Not losing another one. Not like Reyes." } 

\], 

"decision": "abort", 

"decidedBy": "Okafor" 

}\], 

"cargo": { "fuel": 0 }, 

"relationshipChanges": \[ { "from": "Vasquez", "to": "Okafor", "change": \-1 } \], "usedFallback": false 

}

Starship Dispatch · Game Design Document v0.1 3 / 3 