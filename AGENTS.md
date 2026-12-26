# Agent Guide → see CLAUDE.md

The full, authoritative guide for coding agents lives in
**[CLAUDE.md](CLAUDE.md)** at the repository root. **Read it before making
changes** — it covers the hard constraints, the verification gate (`./init.sh`),
and links to every topic doc.

**Documentation, FAQ & web rule (always apply):** Whenever you add, change, or remove any
feature, setting, or user-visible behavior (as opposed to purely technical
refactoring), you **must** update all affected markdown docs (`README.md`,
`PRIVACY.md`, `docs/FORK_FEATURES.md`, `docs/*.md`, `CLAUDE.md`), the in-app
FAQ (`FAQScreen.kt` + strings), and `pennywise-web` (landing page features for
significant additions, help guide, and web FAQ) — and **ask the user for
screenshots** to populate slots for new screen-based features.

**Upstream sync rule (always apply):** Whenever the user asks to check, pull,
or sync commits from upstream (`sarim2000/pennywiseai-tracker`), **automatically**
follow **[docs/UPSTREAM_SYNC_GUIDE.md](docs/UPSTREAM_SYNC_GUIDE.md)** and use
`scripts/upstream_sync.py`. Stay read-only first: fetch upstream, run `status` /
`inspect`, present a structured triage report (safe bug fixes, conflicts/overlaps,
new features, DB schema bumps, UI/fork invariants), and **discuss decisions with
the user before making any branch or file changes**. Never run a plain `git pull`.

This file exists so agents that follow the `AGENTS.md` convention find the
guide. It is intentionally a thin pointer and a *real file* (not a symlink), so
it resolves the same on every checkout mode — Windows without symlink support,
sparse checkouts, the GitHub web UI, and archive/zip exports. `CLAUDE.md` is the
single source of truth; keep guidance there, not here.
