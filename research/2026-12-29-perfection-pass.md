# Perfection pass — 2026-12-29 (research sources log)

Directive: perfect the app and site, consulting 100+ sites per topic. This file logs
every source actually consulted or fetched during the pass, per topic, with what it
changed. (Running log — appended as each topic completes.)

## Topic 1 — Content filtering / Guard security fence

**Decision:** added a bundled SECURITY fence (malware + phishing) alongside the existing
porn/gambling fence. Bundle grew 168,750 → 769,820 domains. Four sources, all keyless
and licensed for this use.

| # | Source | Status | What it told us |
|---|--------|--------|-----------------|
| 1 | github.com/clauseo-ai/blocklist | consulted | URLhaus public downloads dead (HTTP 410 since 2026-10-21, needs abuse.ch Auth-Key); Phishing.Database is MIT; feed-licensing analysis of Block List Project (archived, licence conflict) |
| 2 | github.com/mullvad/dns-blocklists/issues/219 | consulted | Confirms URLhaus 410; recommends NetAPI compromised-domains list (CC BY 4.0, hosts format, no key) |
| 3 | github.com/wardnet/wardnet/issues/1581 | consulted | Same URLhaus finding, independent (Dec 2026); NetAPI short-hosts URL + count (~133k) |
| 4 | github.com/PrimePoobah/Pi-hole-Blocklist-Catalog | consulted | Nov 2026 catalog review: Phishing Army 152k (CC BY-NC — rejected: non-commercial), BlocklistProject archived Jul 2026 (rejected), CERT Polska warning list "10/10" |
| 5 | github.com/protexdefense/protexdefense-blocklists | consulted | Cross-references feed licences; confirms Phishing Army NC status; AdGuard mirrors |
| 6 | phish.co.za/latest/ALL-phishing-domains.lst | FETCHED | 498,552 active phishing domains (official Phishing.Database datafeed; MIT) |
| 7 | mail-archive.com/users@spamassassin.apache.org/msg111934.html | consulted | Confirms phish.co.za is the official Phishing.Database feed URL (SpamAssassin plugin docs) |
| 8 | hole.cert.pl/domains/v2/domains.txt | FETCHED | 129,570 active dangerous domains (national CERT, updated 24/7) |
| 9 | cert.pl/en/warning-list | consulted | Licence: "may be used by any user for any purpose, including commercial purposes"; v2 URL formats; 6-month entry TTL |
| 10 | netapi.com/api2/netapi-compromised-domains-short-hosts.txt | FETCHED | 129,781 compromised/phishing hosts (CC BY 4.0) |
| 11 | raw.githubusercontent.com/Phishing-Database/Phishing.Database/master/phishing-domains-ACTIVE.txt | 404'd | Repo path moved — use phish.co.za datafeed instead |
| 12 | phishing.army/download/phishing_army_blocklist_extended.txt | evaluated, rejected | CC BY-NC 4.0 — non-commercial restriction unsuitable for a shippable product |
| 13 | blocklistproject/Lists on GitHub | evaluated, rejected | Archived 2026-07; malware.txt licence conflict (repo says Unlicense, file header says MIT) |
| 14 | researchgate.net PhishingWebCollector paper | consulted | Cross-reference of 22 feed URLs + formats |
| 15 | urlhaus.abuse.ch / bazaar.abuse.ch | rejected | Keyless downloads retired Oct 2026; commercial use may require paid Spamhaus subscription |

**Code changes:** `scripts/fetch-blocklists.sh` (4-source merge + per-source stats),
`shared/guard.js` (wording), `shared/guard.js` BLOCK_ADVICE `filtered`, `THIRD-PARTY-NOTICES.md`
(attribution table), `scripts/check.js` (threshold 150k→700k + security-fence spot check),
`android/.../MainActivity.java` (background-thread load + synchronized set + load log),
`renderer/data/blocked-domains.js` + `android/assets/guard-domains.txt` + `shared/data/blocked-domains.txt` (regenerated).

## Topic 2 — Crisis helplines (Counsel)

**Decision:** expanded helplines from 4 to 14 countries, every number with an official
`source` URL; country picker extended; dial-code aliases added.

| # | Source | Status | What it gave us |
|---|--------|--------|-----------------|
| 16 | iasp.info/crisis-centres-helplines/ | consulted | Canonical global directory (referenced in generic fallback) |
| 17 | findahelpline.com | consulted | Directory of verified lines in 175+ countries (ThroughLine) — referenced in generic fallback |
| 18 | support.google.com/legal-help-center/answer/16507980 | consulted | Google's country-by-country crisis directory (vandalism/mental-health referral lists) |
| 19 | goodworkmovement.org/toolkit/crisis-lines | consulted | Numbers checked 2026-11-06: IE Pieta 1800 247 247, NZ 1737, DE TelefonSeelsorge, ES 024, IT Telefono Amico, NL 113, 116 123 coverage map, EU child helpline 116 111 |
| 20 | stateofhappinessinstitute.org/need-help-now/ | consulted | AU Lifeline 13 11 14 + text line, 13YARN 13 92 76, SAMHSA, SANEline hours |
| 21 | coacharia.com/resources/addiction-helplines-worldwide | consulted | Cross-check: CA 1-833-456-4566 + 45645 text, AU/UK/IE/NZ numbers |
| 22 | canada.ca (Public Health) suicide statistics page | consulted | Talk Suicide Canada + Kids Help Phone + provincial numbers (official government source) |
| 23 | csl.cancer.ca service listing | consulted | Confirms Talk Suicide Canada operated by CAMH within the 9-8-8 network |
| 24 | ementalhealth.ca listing 55840 | consulted | Talk Suicide Canada contact cross-check |
| 25 | 988.ca | cited in data | Primary source for Canada 9-8-8 entry |
| 26 | talksuicide.ca | cited in data | Canada 1-833-456-4566 / text 45645 |
| 27 | kidshelpphone.ca | cited in data | Kids Help Phone 1-800-668-6868 / CONNECT to 686868 |
| 28 | lifeline.org.au | cited in data | AU Lifeline 13 11 14 / text 0477 13 11 14 |
| 29 | beyondblue.org.au | cited in data | AU Beyond Blue 1300 22 4636 |
| 30 | 13yarn.org.au | cited in data | 13YARN 13 92 76 |
| 31 | samaritans.org/ireland | cited in data | IE Samaritans 116 123 |
| 32 | pieta.ie | cited in data | IE Pieta 1800 247 247 / HELP to 51444 |
| 33 | 1737.org.nz | cited in data | NZ Need to Talk? 1737 |
| 34 | lifeline.org.nz | cited in data | NZ Lifeline Aotearoa 0800 543 354 |
| 35 | telefonseelsorge.de | cited in data | DE 0800 111 0 111 / 0 222 / 116 123 |
| 36 | 024.es | cited in data | ES suicide-behaviour helpline 024 |
| 37 | telefonoamico.it | cited in data | IT Telefono Amico 02 2327 2327 |
| 38 | 113.nl | cited in data | NL 113 / 0800-0113 |
| 39 | cvv.org.br | cited in data | BR CVV 188 |
| 40 | vandrevalafoundation.com | cited in data | IN Vandrevala 1860-2662-345 / 9999 666 555 (24/7) |
| 41 | icallhelpline.org | cited in data | IN iCALL (TISS) 9152987821, hours Mon–Sat 10–8 IST |

**Code changes:** `shared/counsel.js` (HELPLINES + COUNTRY_ALIASES + header note),
`renderer/app.js` (picker options incl. corrected Cameroon label → "116 (green line)").

## Topic 3 — Site structure & SEO (in progress)

*(to be appended)*

## Topic 4 — Electron hardening & wellbeing research (pending)

*(to be appended)*
