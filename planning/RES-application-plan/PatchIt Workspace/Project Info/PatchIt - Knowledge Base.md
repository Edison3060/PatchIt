# PatchIt - Knowledge Base

> **2026-11-02 REBASELINE:** PatchIt is scaffolding only; **no implemented backend, frontend or tested app features**. Slice 0 only. Remediation-task JSON, asset identity, risk acceptance and verified retest require design approval. Read [2026 suite research](../../Suite%20-%20Research%20Refresh%202026-11-02.md) and [modernization roadmap](../../Suite%20-%20Modernization%20Roadmap.md). Old details below are historical, not current version/status claims.

> **What this is:** Consolidated learnings and standing rules for PatchIt. Populated as the project is built and lessons accumulate. Mirrors the role of `PLogIt - Knowledge Base.md` in the PlogIt workspace.
> **Related artifacts:** [`PatchIt - Product Spec.md`](./PatchIt%20-%20Product%20Spec.md) (the bible), [`PatchIt - Process Log.md`](./PatchIt%20-%20Process%20Log.md) (the per-slice record).

---

## 0. Standing rules (never bend)

These are durable constraints that apply across every slice. They are recorded here so they survive across sessions. Most are inherited from the PLogIt build and apply to the whole suite.

- **No comments in source code.** Files `.java`, `.tsx`, `.ts`, `.jsx`, and `.css` must contain zero comments. Code self-documents through naming and structure. Config files (docker-compose, Caddyfile, ci.yml, .env.example, .gitignore, .editorconfig, .gitattributes) keep comments, because those are operational documentation.
- **Honesty about status.** Never claim incomplete work as done. Defer explicitly.
- **Package root:** `io.muzoo.ssc.patchit`.
- **Three test gates before sign-off:** `mvn test`, ESLint and build, and an HTTP-level test script for auth or state-changing endpoints.
- **Check `mvn dependency:tree`** for transitive conflicts when a library is added that shares a namespace with an existing dependency.
- **Verify compiled CSS contains expected Tailwind utilities** after any styles.css or tailwind.config change. Grep the built output, do not trust exit code 0.
- **Verify in browser before cleaning artifacts.** Clean is the last action before handoff, not before verification.
- **Clean all build artifacts** (backend/target, frontend/node_modules, frontend/dist, frontend/tsconfig.tsbuildinfo, .DS_Store, .env) before handoff.
- **Verify external references** (action versions, library coordinates, command flags) against primary sources before claiming they work.
- **All GitHub Actions pinned to full commit SHAs**, not mutable tags. Mutable tags are a supply-chain risk.
- **Trivy installed as a CLI binary**, not via `aquasecurity/trivy-action`, which was compromised in March 2026.

More rules are added here as the build produces new lessons.

---

## 1. Learnings

_Populated as lessons accumulate during the build. Each learning comes from a Process Log entry and is consolidated here so it survives across sessions._

---

## 2. Reference: PLogIt lessons that carry over

These come from the PLogIt build and are very likely to apply to PatchIt, because the stack and the conventions are the same. They are listed here as standing warnings, not as PatchIt-specific findings.

1. **MockMvc bypasses the real CSRF cookie flow.** A separate HTTP-level test script caught a CSRF bug in PLogIt that the MockMvc suite could not. Any auth or state-changing endpoint needs the HTTP-level gate.
2. **LazyInitializationException.** DTO mapping after the `@Transactional` method returns blows up on lazy proxies. Keep DTO mapping inside the service layer, inside the transaction.
3. **Tailwind fails silently when the directives are missing.** A passing build does not prove the stylesheets work. Always grep the compiled CSS for the expected utility classes.
4. **The security library itself can be vulnerable.** Trivy caught a CVE in the OWASP HTML Sanitizer in PLogIt. Fix scanner findings by version bumps, not by suppression.
5. **Dependency hell through transitive namespace collision.** Check `mvn dependency:tree` when a new library shares a namespace with an existing one.

---

*End of Knowledge Base. This file fills as the build progresses.*
