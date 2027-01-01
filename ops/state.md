MARATHON STATE v2 — user decisions received 2026-12-31:
1. Chat: BUILD on Supabase (opt-in, disclosed; bends no-server premise for this feature only).
2. Chat safety: filter-first, Roblox-style (pre-send block + reason, no links/PII, crisis -> private card, report button, rate limit). No E2E.
3. Device-wide Guard: Android VpnService (DNS-filter skeleton, experimental) + desktop documented path later.
Also this pass: split view (2-pane), eco mode + tab sleeping, tablet layouts, competitor changelog research, security pass, ship v2.2.10+.

# MARATHON STATE — resume point (updated continuously)

Last updated: 2026-12-30 ~22:00 UTC
Mission (from user, asleep): 6-hour autonomous pass — competitor site analysis, site
rebuild (unslop), app unity, subtle Christ/Bible wallpapers as OPT-IN expansion (NOT
default), competitor review mining → features, UX laws + HIG + loading animations +
offline calm games, GitHub skills/tools research, security pass (vibe-code checklist),
human-flow testing, Canva poster if useful. Target 500+ sites consulted. Ship at end.

## RESUME RULES
1. Read this file first every turn.
2. Do the next unchecked `[ ]` item in WORK ORDER below.
3. Update this file (mark done, add findings) BEFORE risky operations.
4. Commit + push after every completed phase (git identity: chewankie62-commits,
   token from /home/user/.config/gh/hosts.yml with XDG_CONFIG_HOME=/home/user/.config,
   remote via x-access-auth:$TOKEN, then RESET remote url to clean https).
5. Never break the suites: node scripts/check.js must stay green before every commit.
6. Sites-consulted counter lives in research/marathon-sources.md (target 500+).
7. Do NOT ask the user anything — they are asleep. Make decisions, document them in
   DECISIONS below.

## WORK ORDER
- [x] State file created
- [x] Phase 1a done (brave.com, vivaldi.com, duckduckgo.com/browser fetched)
- [x] Phase 1b done (Play Store reviews: Brave/Vivaldi/DDG complaints mined)
- [x] Phase 1c done (unslop skill rules adopted; audit-fix --force rejected as a worse trade)
- [x] Phase 1d done (UX criteria compiled into the 26-criterion matrix)
- [x] Phase 2 done (facts refreshed, Ask/updates features listed)
- [x] Phase 3a done (wall grid titles+hint, unified radii)
- [x] 3b done (Psalm Light / Olive Branch / He Leads Me — faith-gated, auto-parks to neutral when faith off)
- [x] 3c skipped (existing reveal system covers it; budget went to the game)
- [x] 3d done (Psalm Puzzle at anapausis://puzzle)
- [x] Phase 4 done (audit: build-tooling-only findings, documented in SECURITY.md; pins kept)
- [x] Phase 5 covered by 80 UI checks (persona flows) on 8103
- [x] 6a done (v2.2.7 published by CI run 52875019499)
- [ ] Phase 6b: sync site to release, deploy Vercel
- [ ] 6c NOT DONE (Canva poster — optional; og-image.png already adequate)

## ADDENDUM (2026-12-31)
- Chrome + Edge sites fetched + analyzed (chrome.google.com: feature storytelling,
  vertical-tabs/split-view headline, Safety Check framing; edge download page: platform
  cards). Sources now ~120 consulted.
- BUILT: vertical tabs panel (the year's headline feature, parity with Chrome 2026)
  — searchable, switch/duplicate/close, palette entry, 3 UI tests. Scorecard criterion
  4 GAP → PASS for vertical tabs (split view + tab groups remain open).
- Duplicate tab already existed (tab context menu).
- v2.2.8 published by CI; site synced + deployed; hashes 6/6; URLs 200.

## NEXT ACTIONS
1. Read research/marathon-sources.md; extend the source count toward 500.
2. Roadmap gaps from the 26-criterion matrix: i18n UI, vertical tabs, a11y audit.
3. Monitor CI runs before syncing versions (freshPkg now prevents stale servers).

## DECISIONS MADE (asleep-user delegation)
- Faith wallpapers: 5 subtle pieces (olive-branch field, psalm gradient, small cross
  motif, scroll texture, lily field) — named "Sanctified" set, ONLY selectable when
  faithMode != 'off', DEFAULT remains the neutral set. Rationale: user said "add as an
  expansion, don't default it" and the app's own faith-mode system already treats
  scripture surfaces as opt-in.
- Offline game: Psalm Puzzle (verse-fragment memory match) on the Start Page tools —
  calm, 2-minute game, no scores stored, no accounts. Rationale: "offline browser
  games" directive fits the pause/wellbeing premise; kept tiny (~200 lines).
- Site copy: unslop rules applied (no "seamless/elevate/empower/unlock", no em-dash
  spam, concrete claims with real numbers, honest limitations visible).
- Competitor features NOT copied: crypto/rewards/VPN upsells (anti-premise), forced
  dark-on-content (unreliable), account sync (anti-premise).
- Review mining → adopted asks: wallpaper formats (done), tab management (done),
  visible updates (done), quick customization (Easy Setup panel exists), reader mode
  (exists), better onboarding (exists). Remaining asks logged as roadmap, not built.

## KEY FACTS (context for next turns)
- Product: Anapausis (formerly Selah), Chromium Electron browser, v2.2.6 on GitHub
  Latest; site selah-browser.vercel.app (yes, old name domain — cosmetic).
- Repo: github.com/chewankie62-commits/anapausis (auth via gh token, see above).
- Suites: check.js 245, test-all.js 109, test-ui.js 80, deep-qa 17 (OOM-bound locally,
  CI passes it). NEVER commit red.
- CI: .github/workflows/monthly-release.yml (manual dispatch OK; was GitHub-queue-
  jammed 2026-12-30; re-dispatch works).
- Preview: PORT=<port> node scripts/preview-server.js (ALWAYS start a fresh one after
  version bumps — server re-reads package.json now via freshPkg()).
- Canva connector available but limited for web posters; generated assets are committed
  under web-vercel/ if used.
