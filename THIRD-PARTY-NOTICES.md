# Third-Party Notices

Anapausis bundles and depends on the work of many others. Their licenses require attribution; this file provides it. No bundled library is fetched from the network at runtime — everything ships inside the app.

## Core

| Component | License | Source |
|---|---|---|
| Electron 45.8.2 | MIT | electronjs.org — bundles Chromium 156 (see `LICENSES.chromium.html` inside every installed copy for Chromium's many BSD/Apache/other component licenses) |
| Node.js | MIT | nodejs.org |

## Bundled JavaScript libraries (runtime)

| Component | Version | License | Source | Why |
|---|---|---|---|---|
| pdf.js (Mozilla) | 6.5.438 | Apache 2.0 | github.com/mozilla/pdf.js | renders PDFs in the PDF editor |
| pdf-lib | 1.17.1 | MIT (c) 2019 Andrew Dillon | github.com/Hopding/pdf-lib | writes PDF annotations and form values |

## Build-time / development dependencies (not shipped to users)

| Component | License | Source |
|---|---|---|
| electron-builder | MIT | github.com/electron-userland/electron-builder |
| electron-updater | MIT | github.com/electron-userland/electron-updater |
| playwright-core + @sparticuz/chromium (testing only) | Apache 2.0 / MIT | playwright.dev |
| jsign (Windows signing via JS/Wine-free tooling) | LGPL | github.com/ebourg/jsign |

## Texts

| Text | Rights | Note |
|---|---|---|
| King James Version (KJV) | Public domain in the US; UK Crown rights administered by Cambridge University Press | 182 verses bundled — within Cambridge's published 500-verse non-commercial allowance with "KJV" attribution (cambridge.org, Rights and Permissions) |

## Bundled filter data (Guard)

Fetched at build time by `scripts/fetch-blocklists.sh`, bundled locally, never fetched at runtime.

| List | License | Source | Contents |
|---|---|---|---|
| StevenBlack/hosts — gambling-porn variant | MIT | github.com/StevenBlack/hosts | Porn, gambling and malware domains (~169k) |
| Phishing.Database — ALL-phishing-domains.lst | MIT | phish.co.za/latest/ALL-phishing-domains.lst · github.com/Phishing-Database/Phishing.Database | Active phishing hosts (~499k) |
| CERT Polska (NASK) Dangerous Websites Warning List | Any use, including commercial, per cert.pl/en/warning-list | hole.cert.pl/domains/v2/domains.txt | Confirmed dangerous domains, maintained 24/7 (~130k) |
| NetAPI compromised domains | CC BY 4.0 | netapi.com/api2/netapi-compromised-domains-short-hosts.txt | Confirmed phishing infrastructure (~130k) |

## Cloud AI (optional, user-configured)

| Component | Terms | Note |
|---|---|---|
| NVIDIA NIM hosted models (build.nvidia.com) | NVIDIA API Terms of Use; model licenses (Llama, Mistral, Qwen) apply per model card | Optional provider the user configures with their own key (default endpoint `integrate.api.nvidia.com/v1`). No Anapausis component is bundled; requests go device-to-NVIDIA only when the user enables cloud mode. Meta Llama is offered under the Llama Community License; Mistral and Qwen under their respective Apache 2.0 / model-card terms. |
| OpenAI / Groq / OpenRouter / Ollama | Each provider's own terms | Optional alternative endpoints in the provider list. |

## Fonts / artwork

All interface icons and the Anapausis pause-mark are original SVG drawn for this project (MIT, same as LICENSE).

## Verify

Every license above was checked against the upstream repository's LICENSE file (2026-12-23) and the filter-data sources' published terms (2026-12-29). If you redistribute Anapausis, this file and `LICENSE` must accompany it.
