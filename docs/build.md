# Build, test and release

Use a full JDK 21 and Maven 3.9 or later. Set `JAVA_HOME` to the JDK directory. Maven resolves JavaFX, Gson, JUnit and the coverage plugin from `pom.xml`. Run commands from the repository root.

## Development

```sh
mvn -B -ntp clean verify
mvn javafx:run
```

Verification runs JUnit and checks 85% line coverage per non-UI package. Open `target/site/jacoco/index.html` for the report. JavaFX needs a desktop session.

## Portable Windows x64 package

Use PowerShell on Windows x64 after a clean verification build. Close the development app first.

```powershell
./scripts/api-docs.ps1
./scripts/walkthrough.ps1
./scripts/distribute.ps1
Get-FileHash ./target/dist/*.zip -Algorithm SHA256
Get-Content ./target/dist/SHA256SUMS.txt
```

The first script builds API documentation in `target/api`. Pass `-Repository` to each script if your Maven repository is outside the default `.m2/repository` location. Use the same location for Maven via `-Dmaven.repo.local=PATH`.

The walkthrough opens real JavaFX windows and exercises switching, comparison, missions, editing, reports, presenter controls and a timed trip. The distribution script uses `jpackage`, includes the runtime, extracts the ZIP to a path containing a space and runs the packaged app with `--smoke`. It requires a clean output directory. Run `mvn clean verify` before packaging again.

Only the ZIP and `SHA256SUMS.txt` in `target/dist` are intended for distribution. A loose JAR requires its dependencies. The Windows app is unsigned. Verify its SHA-256 against the matching release before running it. Manually check native file pickers, multiple-monitor projection and display scaling on the target machine.

## Maintainer checklist

1. Make the version in `pom.xml` match the next semantic version. Update the changelog, guide and `docs/releases/vX.Y.Z.md`. The JAR metadata and Windows package read the Maven version.
2. Merge into `main` and wait for both Linux and Windows checks. Tag the tested commit with an annotated `vX.Y.Z` tag. Never move an existing release tag.
3. Push that tag to Studio. The release workflow verifies that the commit is reachable from main and requires matching version metadata and notes. It publishes the Windows artifact only after both jobs pass.
4. Verify the download, checksum and latest release link. If a published build requires a fix, issue a new patch version.

The separate **Verify archived releases** workflow is manual. It checks the two inherited upstream tags and published file hashes, then runs each original Windows smoke test. Its optional restore step creates missing archive releases in Studio without updating existing ones. Historical source-only tags stay source-only.
