# Local Codex Notes

- In Jetpack Compose UI files, do not add explicit `import androidx.compose.foundation.layout.weight`.
- Use `Modifier.weight(...)` only within `RowScope`/`ColumnScope` and rely on scope resolution/import defaults, because this project/toolchain can resolve the explicit `weight` import to an internal symbol and fail compilation.
- When app features/behavior are updated, always verify `README.md` stays consistent with the implementation and update `README.md` as needed.
- Commit changes in small, logical units; create a separate commit per change.
- Do not ask for commit confirmation; proceed with commits automatically when work is complete.
- When the user gives a session-level persistent workflow instruction, add that instruction to `AGENTS.md`.
- If `./gradlew` fails due to wrapper issues, use local Gradle binary at `~/.gradle/wrapper/dists/gradle-8.7-bin/bhs2wmbdwecv87pi65oeuq5iu/gradle-8.7/bin/gradle`.
- Use `git worktree` for sub-agent workflows when beneficial; Codex should decide when to spawn/use a sub-agent worktree.
- Recommended sub-agent flow: `git worktree add ../YondaLog-subagent -b subagent/<topic>` → run sub-agent in that worktree for investigation/experiments → report findings back to main worktree for implementation.
