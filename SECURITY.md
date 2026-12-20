# Security Policy

## Scope

`poop` is an offline-by-default, on-device Android app. It operates no
servers, accounts, cloud sync or telemetry, so the usual hosted-service attack
surface does not apply. What remains is local:

- **Bluetooth Low Energy** — the link to your WHOOP strap.
- **Local SQLite database** — every reading is stored on your device.
- **File imports** — the WHOOP CSV/ZIP export you choose to open, and the files
  you export or share.
- **The update check** — one HTTPS request to the public GitHub releases API,
  which can be switched off.

A useful report is one that lets data leave the device without the
corresponding user action, lets a malicious strap or crafted import file
corrupt the database or run code, or breaks the offline-by-default guarantee.

## Reporting a vulnerability

Report through GitHub's **Private Vulnerability Reporting** on
<https://github.com/k-christ/noop> (Security → Report a vulnerability), so
details stay out of public view until a fix ships. A public issue is fine as a
fallback for anything low-risk.

One advisory per finding is easiest to triage; group them only if they share a
root cause.

Please include, as far as you can without putting anyone at risk:

- A description of the issue and the guarantee it breaks.
- Steps to reproduce.
- The potential impact.
- A suggested fix, if you have one.

Response times depend on maintainer availability; there is no guaranteed SLA.
Confirmed issues are prioritised for the next release.
