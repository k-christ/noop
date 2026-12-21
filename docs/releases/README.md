# Release notes

Create `docs/releases/v<VER>.md` and commit it before cutting a release (for
example `docs/releases/v1.1.0.md` for tag `v1.1.0`).

The file starts with YAML front-matter for the in-app What's New card, followed
by the Markdown body that becomes the GitHub release notes:

```markdown
---
whatsnew:
  title: "Short headline for the in-app What's New card"
  date: "January 2027"
  items:
    - "**Bold lead.** One-line description."
    - "**Another.** ..."
  title_locales:
    de: "Kurze Überschrift"
    es: "..."
    fr: "..."
    pt-PT: "..."
    zh: "..."
    pl: "..."
    ru: "..."
    it: "..."
---

## Highlights

- What changed in this release.
```

`whatsnew.title_locales` is optional, but any missing focus locale falls back
to the English title in that language's What's New card. The release
workflow/script strips the front-matter before writing the GitHub release
body and runs `Tools/appchangelog-gen.py` on the file (requires PyYAML). If
the file is absent, both places use a placeholder.
