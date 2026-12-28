# Anapausis — Privacy Policy

**Effective: 2026-12-23 · Applies to Anapausis Browser 2.1.0+ (all platforms) and anapausis.vercel.app**

This policy is written in plain words because it describes a simple fact: **Anapausis is built so that there is almost nothing to disclose.** It has no account, no sync, no analytics, no ads, and no server of its own — so there is no Anapausis database to breach, sell, or subpoena.

## 1. Who we are

The Anapausis Browser Project — an independent, open-source project (github.com/chewankie62-commits/anapausis). We are not a company; there is no office, no data-processing staff, and no data to process. "We" in this policy means the people who write and distribute this free software.

## 2. What we collect from you

**Nothing.** Anapausis does not transmit anything to us, because nothing Anapausis operates receives anything. We could not read your data if we wanted to — it never reaches us.

## 3. What the app stores on your device (your data, your machine)

- Browsing: history, cookies, and site storage (in the app's local profile; clearable any time in Settings, or wiped on quit if you enable "Clear browsing data on exit")
- Your bookmarks, speed-dial shortcuts, workspaces, and journal
- Guard lists and settings; the optional Guard PIN (stored only as a salted scrypt hash)
- Counsel conversations (in memory while the page is open; nothing is written to disk)
- Daily Scripture state and statistics (verses read, items held back)
- If you enable the optional cloud AI: **your provider API key**, stored in the same local profile file

Under GDPR, this is processing you do for purely personal/household purposes on your own device — the app is a tool, and you control the data. Under GDPR Article 9, data revealing religious beliefs is "special category" data; **Anapausis's design keeps such data on your device**, where no one else processes it at all.

## 4. The only network requests the app can make (complete list)

1. **Update check** — at most once every 20 hours: a request to GitHub's releases API (`api.github.com/repos/chewankie62-commits/anapausis/releases/latest`) carrying only your IP and the app's User-Agent. Result stored locally. **Off-switch:** Settings → Search & Privacy → "Look for updates". When installed updates are found they download in the background (SHA-512-verified) and install when you quit. Turn the switch off and the app makes **zero** automatic requests.
2. **News feed** — opt-in, off by default. Only when enabled and on screen: direct RSS requests to the publisher feeds named in SOURCES.md (christianitytoday.com, thegospelcoalition.org, relevantmagazine.com, focusonthefamily.com, feeds.bbci.co.uk, feeds.npr.org, pbs.org, feeds.arstechnica.com, nasa.gov). Cached locally 10 minutes.
3. **Cloud AI (Counsel)** — opt-in, off by default. Only if you enable it and store your own key: your typed words (plus the last few messages of the current conversation) go **directly to the AI provider you chose** — for example api.openai.com. Anapausis runs no relay; the provider's own privacy terms govern that request. Your key is stored only on this device and is never sent anywhere except in that provider's Authorization header.
4. **Your browsing** — the normal traffic of the sites you choose to visit. Same as any browser; governed by each site.

Nothing else: no crash reporting, no font/CDN fetches, no telemetry, no "anonymous statistics", no component updates (Chromium background networking is disabled).

## 5. What the website (anapausis.vercel.app) does

The site is static files on Vercel. It sets no tracking cookies and loads no analytics or third-party scripts. Vercel (the host) sees standard request logs (IP, user agent) under its own policies — that is true of every website host. The site links to policy documents in the repository.

## 6. Children

Anapausis is a general-audience browser. The Guard and its PIN lock are family aids, not a parental-control product, and they collect nothing from anyone. See TERMS.md §3–4 for the honest limits.

## 7. Your rights

Because we hold no data, there is nothing to access, correct, export, or delete from our side — **you already have all of it**; it lives in your local profile, and Settings can clear it. For data held by others on your behalf: your browsing sites (they hold what they hold), your AI provider (in cloud mode), and Vercel (site logs) — each has its own policy and process.

## 8. Changes

If a future version ever adds a network behavior, this document changes with it, the change is described in release notes, and (where consent is needed) it will be opt-in. The app's "Look for updates" notices point here.

## 9. Source and verification

Everything above is checkable: the source is public, and PRIVACY.md (the engineer's report) documents how each claim was verified, including traffic captures. Third-party licenses: THIRD-PARTY-NOTICES.md.
