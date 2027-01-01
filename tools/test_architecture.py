#!/usr/bin/env python3
"""Tests of tools/architecture.py: what each rule catches and what it lets through.  python3 -I tools/test_architecture.py"""
import importlib.util
import pathlib
import re
import unittest

HERE = pathlib.Path(__file__).resolve().parent
spec = importlib.util.spec_from_file_location("architecture", HERE / "architecture.py")
architecture = importlib.util.module_from_spec(spec)
spec.loader.exec_module(architecture)

UI = "feature/notes/impl/src/commonMain/kotlin/app/notes/impl/ui/NotesScreen.kt"
STATE = "feature/notes/impl/src/commonMain/kotlin/app/notes/impl/presentation/NotesViewModel.kt"
STORE = "core/notes/src/commonMain/kotlin/app/core/notes/data/NotesStore.kt"
ACTIVITY = "apps/shop-android/src/main/kotlin/app/shop/MainActivity.kt"

# rule: [(path, text that breaks it)], [(path, text that does not)]
CASES = {
    "firestore-address": (
        [(STORE, 'val url = "https://firestore.googleapis.com/v1"')],
        [("foundation/network/src/commonMain/kotlin/A.kt", 'host == "firestore.googleapis.com"')]),
    "firestore-fields": ([(STORE, 'put("stringValue", name)')], [(STORE, "FirestoreValue.str(name)")]),
    "network-by-hand": (
        [(STORE, "import io.ktor.client.HttpClient")],
        [("foundation/data/src/commonMain/kotlin/A.kt", "import io.ktor.client.HttpClient")]),
    "run-catching": (
        [(STORE, "val a = runCatching { read() }")],
        [(STORE, "val a = attempt { read() }"), (STORE.replace("commonMain", "androidMain"), "runCatching { read() }")]),
    "viewmodel-in-its-file": (
        [(UI, "@Composable\nfun Notes() {}\n\nclass NotesViewModel : ViewModel()")],
        [(STATE, "class NotesViewModel : ViewModel()"), (UI, "@Composable\nfun Notes(model: NotesViewModel) {}")]),
    "layers-backwards": (
        [(STATE, "import app.notes.impl.ui.label")],
        [(STATE, "import app.notes.impl.data.NotesStore"), (UI, "import app.notes.impl.ui.label")]),
    "animation-by-hand": (
        [(UI, "import androidx.compose.animation.AnimatedVisibility"), (UI, "import androidx.compose.animation.core.animateFloatAsState")],
        [(UI, "import dev.keel.foundation.designsystem.motion.appearIn"),
         ("foundation/designsystem/src/commonMain/kotlin/A.kt", "import androidx.compose.animation.Crossfade")]),
    "state-with-function": (
        [(STATE, "data class NotesUiState(\n    val title: String,\n    val minutes: (Int) -> Int,\n)")],
        [(STATE, "data class NotesUiState(\n    val minutes: Map<Int, Int>,\n)\n\nclass X(\n    val go: () -> Unit,\n)")]),
    "cache-by-hand": (
        [(STORE, "remote.load()\njson.decodeFromString(a)\nsettings.putString(k, v)")],
        [(STORE, "CachedResource(remote.load())\njson.decodeFromString(a)\nsettings.putString(k, v)"),
         (STORE, "json.decodeFromString(a)\nsettings.putString(k, v)")]),
    "back-arrow": (
        [(UI, "Icon(Icons.AutoMirrored.Filled.ArrowBack, null)")],
        [(UI, "Icon(IconToken.Back.imageVector, null)"), ("foundation/designsystem/component/Icons.kt", "Icons.Filled.ArrowBack")]),
    "sheet-in-a-dialog": (
        [(UI, "screen<Note>(metadata = DialogSceneStrategy.dialog()) { KeelSheet(onDismiss, title = null) {} }")],
        [(UI, "sheet<Note> { KeelSheet(onDismiss, title = null) {} }"), (UI, "screen<Note>(metadata = DialogSceneStrategy.dialog()) { Text(a) }")]),
    "bars-after-startup": (
        [(ACTIVITY, "setOnExitAnimationListener { it.remove(); edgeToEdge() }\nfun edgeToEdge() = enableEdgeToEdge()")],
        [(ACTIVITY, "setOnExitAnimationListener { it.remove(); edgeToEdge(); window.restoreBarIcons() }\nfun edgeToEdge() = enableEdgeToEdge()"),
         (ACTIVITY, "enableEdgeToEdge()")]),
    "exposed-sdk": (
        [("core/notes/build.gradle.kts", "api(libs.ktor.client.core)")],
        [("core/notes/build.gradle.kts", "implementation(libs.ktor.client.core)"), ("foundation/network/build.gradle.kts", "api(libs.ktor.client.core)")]),
    "design-nobody-sees": (
        [(UI, "@Provides\n@IntoSet\nfun login(): LoginDesign = LoginDesign { state, actions -> }"),
         (UI, "@Provides @IntoSet @SingleIn(AppScope::class)\ninternal fun login(look: Look): LoginDesign = Login(look)"),
         (UI, "@ContributesIntoSet(AppScope::class, binding = binding<LoginDesign>())\nclass Login : LoginDesign")],
        [(UI, "@Provides\n@IntoSet\nfun login(): ScreenDesign = LoginDesign { state, actions -> }"),
         (UI, "@Provides @IntoSet\nfun look(): AppLook = ShopLook()\n\nfun login(): LoginDesign = LoginDesign { state, actions -> }"),
         (UI, "@ContributesIntoSet(AppScope::class, binding = binding<ScreenDesign>())\nclass Login : LoginDesign")]),
    "base-with-extras": (
        [("foundation/data/build.gradle.kts", "api(projects.extras.purchases)"), ("feature/profile/impl/build.gradle.kts", 'implementation(project(":extras:drawing"))')],
        [("feature/plans/impl/build.gradle.kts", "implementation(projects.extras.purchases)"),
         ("feature/home/impl/build.gradle.kts", "implementation(projects.extras.purchases)")]),
    "missing-document": (
        [(UI, "// See docs/not-there.md")],
        [(UI, "// See docs/testing.md"), (UI, "// https://example.com/docs/not-there.md")]),
}


class ArchitectureTest(unittest.TestCase):
    def test_every_rule_has_its_cases(self):
        self.assertEqual(set(architecture.RULES), set(CASES))

    def test_each_rule_catches_what_it_should_and_nothing_else(self):
        for rule, (bad, good) in CASES.items():
            for path, text in bad:
                self.assertTrue(architecture.breaks(rule, path, text), f"{rule} lets through: {text}")
            for path, text in good:
                self.assertFalse(architecture.breaks(rule, path, text), f"{rule} catches: {text}")

    def test_it_looks_at_every_folder_with_modules(self):
        settings = (architecture.ROOT / "settings.gradle.kts").read_text(encoding="utf-8")
        self.assertEqual(set(re.findall(r'file\("(\w+)"\)\.modules\(\)', settings)) - set(architecture.ROOTS), set())
        self.assertTrue({"apps", "foundation", "extras"} <= {p.split("/")[0] for p in architecture.sources()})

    def test_the_base_debt_names_files_that_exist(self):
        for files in architecture.load(architecture.BASE_DEBT).values():
            for path in files:
                self.assertTrue((architecture.ROOT / path).exists(), path)


if __name__ == "__main__":
    unittest.main()
