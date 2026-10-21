---
description: 'Working with the PortalPOM - lifecycle, dependencies, rules, quirks, releasing and versioning'
applyTo: '**/pom.xml'
---

# Working in a project that uses the PortalPOM

## What the parent gives you

This project inherits the Mail & Media parent POM (**portalpom3**). It manages
versions and configuration for virtually all dependencies and plugins,
imports the Spring Boot / Spring Cloud / Hammer / Neo / Spock BOMs, runs
strict enforcer compliance rules, and provides opt-in packaging features
(Docker, native image, Debian) via marker files. Assume anything build-related
is already configured in the parent before configuring it locally.

## Key defaults

| Area                  | Default                                                                                                                                                     |
| --------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Java                  | `java.version` = **25** (`maven.compiler.release`), `proc=full`, `-parameters` on                                                                           |
| Minimum Maven         | 3.9.0 (enforced)                                                                                                                                            |
| Toolchains            | Auto-activated when `~/.m2/toolchains.xml` exists; JDK selected via `java.version`                                                                          |
| Encoding              | UTF-8                                                                                                                                                       |
| Spring Boot           | BOM import, version property `spring-boot.version`                                                                                                          |
| Spring Cloud          | BOM import, `spring-cloud-dependencies.version`                                                                                                             |
| Test order            | Surefire **and** Failsafe run tests in `random` order                                                                                                       |
| Failsafe              | `useModulePath=false`; ITs bound to `integration-test`/`verify`                                                                                             |
| JaCoCo                | `prepare-agent` runs by default                                                                                                                             |
| Sonar                 | `sonar.exclusions` defaults to generated sources/resources via `portalpom.sonar.exclusions`                                                                 |
| Reproducible builds   | `project.build.outputTimestamp` = `${git.commit.time}` (from git-commit-id-maven-plugin); `git.properties` generated; `Scm-*` manifest entries in JARs/WARs |
| Spring Boot plugin    | repackage classifier **`exec`**, Lombok excluded from the fat jar                                                                                           |
| Install/Deploy        | `installAtEnd` / `deployAtEnd` = true                                                                                                                       |
| Release               | `maven-release-plugin` with `ONOArtifactoryVersionPolicy`, `release:stage`, goals `deploy sonar:sonar`, tag format `v@{project.version}`                    |
| versions-maven-plugin | `generateBackupPoms=false`                                                                                                                                  |

## Dependencies

- **Never add `<version>` to a dependency without checking first** whether the
  parent (or an imported BOM) already manages it:
  `mvn help:effective-pom | grep -A2 <artifactId>` or
  `mvn dependency:tree -Dincludes=<groupId>`.
- **To change a managed version, override its property**, not the
  `dependencyManagement`. Every managed version has a property named
  `IDENTIFIER.version` (e.g. `spring-boot.version`, `org.slf4j.version`).
  Example: `<spring-boot.version>4.1.0</spring-boot.version>`. Only do this
  deliberately — version bumps normally come with a new portalpom release
  (usually via Renovate).
- Test libraries managed by the parent (dbunit, easymock, unitils, …) default
  to `test` scope; add `<scope>compile</scope>` explicitly if you really need
  them in main code.


### Hard rules enforced at build time (enforcer fails the build)

- **Lombok must never be in `compile` scope** — use `<scope>provided</scope>`.
- **No `slf4j-log4j*` / `slf4j-reload4j` in `compile` scope** — production
  logging is logback.
- **No SNAPSHOT dependencies in releases.**
- **No duplicate classes** on the compile/runtime classpath. Fix with
  `<exclusions>`; only as a last resort create the marker file
  `.portalpom3-profiles/mamido-ignore-duplicate-classes` (downgrades to WARN).
- **Every plugin needs an explicit version** unless the parent already manages
  it (most standard plugins are managed — omit the version for those).

### Required project metadata (enforcer fails on TODOs / inherited defaults)

The POM must define real values (used for Package-QA, EAM, and Docker OCI
labels) — never leave `TODO` in them and never rely on the parent's values:

```xml
<name>…</name>
<description>…</description>
<url>https://mam-confluence.1and1.com/x/… or https://git.mam.dev/GROUP/REPO</url>
<scm><url>https://git.mam.dev/GROUP/REPO</url></scm>   <!-- no .git suffix -->
<issueManagement><system>JIRA</system><url>https://jira.mam.dev/browse/…</url></issueManagement>
<ciManagement><system>GitLab</system><url>${project.scm.url}/-/pipelines</url></ciManagement>
```

## Build behaviour to be aware of

- **Java version:** default is Java 25 (`java.version` property). Override
  with `<java.version>21</java.version>` if needed; anything below 21 only
  warns but is deprecated. If `~/.m2/toolchains.xml` exists, the
  toolchains-plugin activates automatically and picks the JDK matching
  `java.version`. Maven ≥ 3.9 is required.
- **Resource filtering:** `src/main/resources/**/application*.yml|properties`
  are filtered with **`@` delimiters only** — write `@project.version@`, and
  note that Spring's `${…}` placeholders pass through unchanged. All other
  resources are copied unfiltered.
- **Random test order:** surefire and failsafe run tests in `random` order by
  default. Tests must not depend on execution order; a "flaky" test that
  passes in isolation but fails in the suite is often an order dependency.
- **Test naming:** unit tests run in `test` (surefire), `*IT` classes run in
  `integration-test`/`verify` (failsafe). `mvn verify` runs both.
- **Spring Boot packaging:** the parent's build extension provides the
  `spring-boot-jar` packaging; the repackaged fat jar gets classifier
  **`exec`** (`target/<finalName>-exec.jar`). Lombok is excluded from it.
- **Reproducible builds:** `project.build.outputTimestamp` is derived from the
  git commit time (git-commit-id-maven-plugin); builds outside a git checkout
  still work, and a `git.properties` plus `Scm-*` manifest entries are
  generated.
- **JaCoCo** `prepare-agent` and CycloneDX SBOM generation run by default —
  don't add them again.
- **Sonar exclusions:** extend rather than replace:
  `<sonar.exclusions>${portalpom.sonar.exclusions},src/gen/**</sonar.exclusions>`.
- **Spock/Groovy tests:** the `gmavenplus-plugin` is pre-configured; to use
  `src/test/groovy`, just add the plugin (no version, no config) to
  `<build><plugins>` and depend on `org.spockframework:spock-core`.

## Opt-in features via marker files

Features are enabled by creating **empty marker files** under
`.portalpom3-profiles/` in the project root (commit them):

| Marker file                               | Effect                                                                                                              |
| ----------------------------------------- | ------------------------------------------------------------------------------------------------------------------- |
| `spring-boot-docker`                      | Build a Docker image of the exec-jar during `mvn package`, push during `deploy`                                     |
| `spring-boot-docker-native`               | GraalVM native-image Docker build; requires `src/main/resources/META-INF/native-image/argfile` (empty file is fine) |
| `spring-boot-deb`                         | Debian package with systemd unit                                                                                    |
| `spring-boot-deb-multiversion`            | Side-by-side installable Debian packages (additional to `spring-boot-deb`)                                          |
| `spring-restdocs`                         | Render Spring REST Docs asciidoc from `src/main/asciidoc/spring-restdocs`, attach `-restdocs.zip`                   |
| `spring-cloud-contract`                   | Generate CDC tests/stubs (set `spring-cloud-contract.baseClassForTests` or `…packageWithBaseClasses`)               |
| `mamido-ignore-duplicate-classes`         | Downgrade duplicate-class check to WARN (last resort)                                                               |
| `portalpom-allow-plugins-without-version` | Downgrade plugin-version check to WARN (discouraged)                                                                |

## Docker specifics

- Image name defaults to `${docker-maven-plugin.repoPrefix}/%g/%a`
  (`cr.mam.dev/internal/<last-groupId-segment>/<artifactId>`). If the last
  groupId segment differs from the project's GitLab group, override
  `docker-maven-plugin.name` (keep the `${docker-maven-plugin.repoPrefix}/`
  prefix — an enforcer rule checks it), e.g.
  `<docker-maven-plugin.name>${docker-maven-plugin.repoPrefix}/MYGROUP/%g/%a</docker-maven-plugin.name>`.
- The base image is auto-selected from `java.version`
  (`baseimage.jdk21`/`baseimage.jdk25`); set `docker-maven-plugin.from` to
  pin a different one.
- Without local Docker, build with `-Ddocker.skip=true`.
- Custom image labels must be `net.oneandone.resources.XX` with `XX` ≥ 20.

## Useful commands

```bash
mvn verify                         # full build incl. ITs, enforcer, jacoco
mvn verify -Ddocker.skip=true      # when Docker is unavailable locally
mvn help:effective-pom             # see everything inherited from the parent
mvn dependency:tree                # check resolved (managed) versions
mvn versions:display-parent-updates   # check for newer portalpom releases
```

## Releasing

Releases run via GitLab CI (mamido/auto-devops) using
`maven-release-plugin` + `release:stage` with the
**ONOArtifactoryVersionPolicy**: keep the POM version at `MAJOR-SNAPSHOT` or
`MAJOR.MINOR-SNAPSHOT`; the concrete release number is computed from
Artifactory automatically. Tags are `v<version>`. Don't hand-edit versions to
"prepare" a release, and never release with SNAPSHOT dependencies.

## When the build fails with an enforcer error

Read the message — the rules carry explicit remediation hints (Confluence
links). Typical fixes: fill in the metadata fields above, move Lombok to
`provided`, exclude a transitive duplicate-class offender, or pin a plugin
version. Do **not** disable the enforcer plugin or set `enforcer.fail=false`
to get past a failure in real projects.
