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
- [ ] Phase 1a: competitor site fetches (6+ sites) → research/marathon-sources.md
- [ ] Phase 1b: competitor review mining (4+ searches) → DECISIONS below
- [ ] Phase 1c: unslop + GitHub skills/tools + security-guideline searches
- [ ] Phase 1d: UX laws + HIG + loading-animation + offline-game research
- [ ] Phase 2: site rebuild — competitor-grade structure, unslop copy
- [ ] Phase 3a: app unity pass (tokens: radius/spacing/shadow consistency)
- [ ] 3b: Sanctified wallpaper set (5 scripture-tinged, OPT-IN, non-default)
- [ ] 3c: loading animation (verse-breathing internal loader)
- [ ] 3d: offline calm game: Psalm Puzzle (memory match, verses) on new tab
- [ ] Phase 4: security pass (npm audit, CSP, no-eval, input gates)
- [ ] Phase 5: human-flow testing (personas via Playwright on preview)
- [ ] Phase 6a: suites green → commit → CI release
- [ ] Phase 6b: sync site to release, deploy Vercel
- [ ] 6c: Canva poster (optional — assets/ og + poster)

## NEXT ACTIONS (for the NEXT turn, in order)
1. Read research/marathon-sources.md — count consulted sites; if < 500, continue
   searching in batches (2 searches/call) and append sources.
2. Check CI run for the release with the Android multi-tab + wallpapers work:
   gh run list --repo chewankie62-commits/anapausis --limit 1 (was queued on GitHub).
3. When a NEW release (v2.2.7+) is published: sync site (node scripts/sync-release-data.js),
   sed version strings in web-vercel/index.html + index.template.html, deploy Vercel
   (XDG_DATA_HOME=/home/user/.local/share; npx vercel deploy --prod --yes).
4. Then continue: 500-site quota, more review mining, feature polish from DECISIONS.
5. Deep-QA is sandbox-OOM-bound — rely on CI (it passes on runners).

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
