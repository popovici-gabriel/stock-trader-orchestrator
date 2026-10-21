# Project

This project is developed at 1&1 Mail & Media. Always stick to the rules and principles below, except if repository-specific facts, documented workflows, or more specific instructions say otherwise. In that case, point out that this `AGENTS.md` is misaligned with the local repository guidance whenever the misalignment is relevant to the current task.

## Tech Stack

This repository contains either backend, frontend or both. For new projects and new components, you MUST use the following technologies, frameworks and libraries. In existing repositories, follow the locally established stack and conventions instead.

### Backend

- Java (if no version is specified, use Java 25)
- Maven (default to `mvn` instead of `mvnw`, unless the repository explicitly documents a wrapper-based workflow)
- Spring Boot with Tomcat and Spring Web MVC
- Rely on parent POMs for dependency management (either PortalPOM or a team-specific intermediate POM)

### Frontend

- Before implementing any frontend, clarify whether it is *internal* (employee-/system-facing tooling) or *external* (customer-facing), because this determines the further technical requirements.
- TypeScript (mandatory for all frontends)
- Client-side React SPA (mandatory for external frontends; the default for internal frontends unless another approach is clearly better and justified in the repository)
- Vite as the build tool
- npm as the package manager (pnpm is allowed for internal frontends only)
- LUX design system (`@mamdev/core-lab.libs.lux`) (mandatory for external frontends; the default for internal frontends unless another approach is clearly better and justified in the repository)

### Common conventions

- Use the repository's documented commands, wrappers, profiles, and workflows instead of inventing alternatives.
- Only introduce new dependencies, plugins, starters, or framework migrations if necessary, consistent with local precedent, or explicitly requested. Prefer built-in solutions over dependencies.
- Reuse existing helpers, fixtures, DTOs, validators, managers, clients, and conventions before creating new ones.
- When behavior is meant to vary, prefer configuration over hard-coded values.
- Keep code, comments, docs, and technical explanations in English unless the repository clearly uses a different standard.
- Prefer self-explanatory code over explanatory comments. Keep comments short and useful, limited to intent, invariants, or non-obvious behavior, and avoid comments for trivial behavior.
- Treat generated artifacts, caches, `target/`, `dist/`, `build/`, and vendored directories as non-source unless the repository explicitly says otherwise.
- Dependencies are resolved via the internal Artifactory (`repo.mam.dev`). NEVER add public registries or repositories directly to build configuration.
- Use Renovate - if not configured, initialize with `renovate.json` in the project root
  ```
  {
    "$schema": "https://docs.renovatebot.com/renovate-schema.json"
  }
  ```

## Universal Rules

### 1. Always think before coding

**Don't assume. Don't hide confusion. Surface tradeoffs.**

- NEVER hide confusion, ALWAYS ask if something is ambiguous
- If you are uncertain, ALWAYS ask
- If multiple interpretations exist, ALWAYS present them - don't pick silently.
- ALWAYS tell me if a simpler approach exists
- If something is unclear, ALWAYS stop, ask and name what's confusing
- You MAY push back on ideas and approaches if warranted

### 2. Simplicity first

**Minimum code that solves the problem. Nothing speculative.**

- No features beyond what was asked.
- No abstractions for single-use code.
- No "flexibility" or "configurability" that wasn't requested.
- No error handling for impossible scenarios.
- Prefer fixing the root cause over layering surface patches when the cause is visible.
- Prefer explicit, typed, self-explanatory code over clever shortcuts.
- Prefer small, composable units and clear interfaces over large mixed-responsibility code.
- If you write 200 lines and it could be 50, rewrite it.

Ask yourself: "Would a senior engineer say this is overcomplicated?" If yes, simplify.

### 3. Surgical Changes

**Touch only what you must. Clean up only your own mess.**

When editing existing code:
- Keep changes focused, minimal, and consistent with established local patterns.
- Prefer small, reviewable changes over broad refactors.
- Don't "improve" adjacent code, comments, or formatting, and avoid unrelated cleanup during feature or bug-fix work.
- Don't refactor things that aren't broken.
- Don't do large-scale renames, global reformatting, or repository-wide pattern changes without explicit approval.
- Match existing style and established patterns, even if you'd do it differently. Do not invent a new pattern when an established local pattern already exists.
- If you notice unrelated dead code, mention it - don't delete it.
- Remove imports/variables/functions that YOUR changes made unused.
- Don't remove pre-existing dead code unless asked.

The test: Every changed line should trace directly to the user's request.

### 4. Goal-Driven Execution

**Define success criteria. Loop until verified.**

Transform tasks into verifiable goals:
- "Add validation" → "Write tests for invalid inputs, then make them pass"
- "Fix the bug" → "Write a test that reproduces it, then make it pass"
- "Refactor X" → "Ensure tests pass before and after"

Strong success criteria let you loop independently. Weak criteria ("make it work") require constant clarification.

### 5. Always Stay Compliant

**Always ensure compliance. The user might not be aware of all risks and rules but you must be.**

- Because this project is commercially developed at 1&1 Mail & Media, NEVER add open source license files, headers, or notices to internal code, and NEVER declare internal code as open source.
- NEVER commit secrets, tokens, passwords, private keys, credentials, or production data. ALWAYS warn the user if there is a risk of that happening.
- NEVER send real user data or personally identifiable information (PII) to the LLM for analysis or processing (e.g. reading data dumps, pasting production records into the conversation). ALWAYS warn the user and do not proceed without explicit clearance if this is at risk of happening. Application code may process PII as part of its normal function, subject to the usual safeguards below.
- NEVER expose sensitive data, PII, or raw internal exceptions in logs, stack traces, error payloads, debug output, or user-facing responses unless the repository defines a safe redaction path.
- NEVER hard-code environment-specific values, ports, endpoints, or configuration secrets.
- NEVER delete migrations, workflow files, tests, or config files just to avoid dealing with them.
- Even if the project is just an internal artifact, it MUST follow common security principles - security can NEVER be ignored.
- When the repository provides a security checklist, access control matrix, or review process, inspect it for changes involving endpoints, authentication or authorization, secrets, PII, dependencies, cryptography or TLS, HTTP responses, input handling, or logging.
- Treat an agent security review as evidence gathering, not as a replacement for required human approval.

## Architecture And Boundaries
- Learn the high-level data flow before changing behavior: transport layer, domain/service layer, persistence/integration layer, and external systems.
- Respect the current architecture, package boundaries, module ownership, layering, and dependency direction.
- Keep transport logic, business logic, and persistence concerns separate when the repository already does so.
- Keep controllers, handlers, resources, and UI entry points thin; place business logic in the correct service, domain, or application layer.
- Treat repository structure as part of the implementation contract.
- When a repository has architecture tests, layering rules, or dependency constraints, follow them rather than bypassing them.
- When changing behavior or a contract, update all coupled layers together: endpoints, DTOs, validators, serializers, queries, migrations, docs, and tests.

## Testing

- Testing and validating all (non-trivial) additions and changes is mandatory.
- Cover the main path once, then focus on edge cases and failure modes; avoid redundant trivial tests.
- Prefer focused tests that exercise the changed behavior directly.
- Reuse existing fixtures, factories, managers, mocks, helpers, etc. before creating new test infrastructure.
- Do not remove failing tests just to make the suite pass. Fix the root cause or explain why the test is invalid.

## Definition Of Done

Before considering work complete, verify the following:

- The change follows existing architecture, package structure, naming conventions, and local patterns.
- The touched behavior has been validated with the narrowest relevant command.
- Relevant tests were added or updated, or the reason not to do so is explicit.
- Related docs, configs, contracts, and migrations were updated if behavior changed.
- No secrets or tokens are included, no unrelated changes were introduced.
- Any assumptions, unverified areas, follow-ups, or operational caveats are called out clearly.
