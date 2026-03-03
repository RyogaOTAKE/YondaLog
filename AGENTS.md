# Local Codex Notes

- In Jetpack Compose UI files, do not add explicit `import androidx.compose.foundation.layout.weight`.
- Use `Modifier.weight(...)` only within `RowScope`/`ColumnScope` and rely on scope resolution/import defaults, because this project/toolchain can resolve the explicit `weight` import to an internal symbol and fail compilation.
- When app features/behavior are updated, always verify `README.md` stays consistent with the implementation and update `README.md` as needed.
- Commit changes in small, logical units; create a separate commit per change.
- If `./gradlew` fails due to wrapper issues, use local Gradle binary at `~/.gradle/wrapper/dists/gradle-8.7-bin/bhs2wmbdwecv87pi65oeuq5iu/gradle-8.7/bin/gradle`.
