PATCH v0.2.3 — fixes Gradle plugin version resolution.

Upload/replace these four paths in your repository:
1. build.gradle.kts (repository root)
2. settings.gradle.kts (repository root)
3. app/build.gradle.kts (inside app folder)
4. .github/workflows/android.yml

IMPORTANT:
- Root build.gradle.kts declares plugin versions 8.7.3 and 2.0.21 with apply false.
- app/build.gradle.kts applies the plugins without versions.
- Workflow pins Gradle 8.9. Do not use Gradle 9.9.3 with Android Gradle Plugin 8.7.3.
- Delete or rename duplicate files such as `build.gradle (1).kts`; they should not be used.
- Keep MainActivity.kt and other app source files unchanged.
