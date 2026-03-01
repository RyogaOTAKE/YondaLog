# Local Codex Notes

- In Jetpack Compose UI files, do not add explicit `import androidx.compose.foundation.layout.weight`.
- Use `Modifier.weight(...)` only within `RowScope`/`ColumnScope` and rely on scope resolution/import defaults, because this project/toolchain can resolve the explicit `weight` import to an internal symbol and fail compilation.
