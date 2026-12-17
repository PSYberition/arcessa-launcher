package com.psyberition.arcessa.data

import com.psyberition.arcessa.data.SettingsBackup.Value
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsBackupTest {
    private val hidden = setOf("com.secret/.Main")

    private val main = mapOf(
        "surface_style" to Value.S("Dark"),
        "surface_border" to Value.B(true),
        "grid_columns_drawer" to Value.I(3),
        "card_custom_color" to Value.I(0xFF112233.toInt()),
        "last_check" to Value.L(1234567890123L),
        "scale" to Value.F(1.5f),
        "set_key" to Value.Strings(setOf("a", "b \"quoted\"")),
        AppVisibilityStore.PREF_HIDDEN to Value.S("com.secret/.Main"),
        HiddenAppsLock.LEGACY_PREF_DEVICE_LOCK to Value.B(true),
        HistoryStore.PREF_HISTORY to Value.S("app:one\napp:two"),
        "hidden_pin_hash" to Value.S("deadbeef"),
        AppVisibilityStore.PREF_EXCLUDED to Value.S("com.other/.A\ncom.secret/.Main"),
    )

    @Test
    fun hiddenAppsTheirPinAndHistoryNeverLeaveTheDevice() {
        val out = SettingsBackup.exportable(SettingsBackup.MAIN, main, hidden)
        assertFalse(AppVisibilityStore.PREF_HIDDEN in out)
        assertFalse(HiddenAppsLock.LEGACY_PREF_DEVICE_LOCK in out)
        assertFalse(HistoryStore.PREF_HISTORY in out)
        assertFalse("hidden_pin_hash" in out)
        assertEquals(Value.S("com.other/.A"), out[AppVisibilityStore.PREF_EXCLUDED])
        assertEquals(Value.S("Dark"), out["surface_style"])
        val text = SettingsBackup.encode(SettingsBackup.Backup("1.6.0", mapOf(SettingsBackup.MAIN to out)))
        assertFalse(text.contains("com.secret"))
        assertFalse(text.contains("deadbeef"))
    }

    @Test
    fun aHiddenAppsNameAndTagsStayOut() {
        val names = mapOf("com.secret/.Main" to Value.S("Diary"), "com.other/.A" to Value.S("Mail"))
        val out = SettingsBackup.exportable("arcessa_app_names", names, hidden)
        assertEquals(setOf("com.other/.A"), out.keys)
    }

    @Test
    fun encodeAndDecodeRoundTripEveryType() {
        val out = SettingsBackup.exportable(SettingsBackup.MAIN, main, hidden)
        val backup = SettingsBackup.Backup("1.6.0", mapOf(SettingsBackup.MAIN to out, "arcessa_tag_names" to emptyMap()))
        val decoded = SettingsBackup.decode(SettingsBackup.encode(backup))
        assertEquals(backup, decoded)
    }

    @Test
    fun badOrForeignFilesAreRefused() {
        assertNull(SettingsBackup.decode("not json"))
        assertNull(SettingsBackup.decode("{\"format\": \"other\", \"version\": 1, \"files\": {}}"))
        assertNull(SettingsBackup.decode("{\"format\": \"arcessa-settings\", \"version\": 99, \"files\": {}}"))
        // A file that isn't one of ours inside a valid backup is ignored, so the lock file can never be written.
        val sneaky = SettingsBackup.decode("{\"format\": \"arcessa-settings\", \"version\": 1, \"files\": {\"arcessa_hidden_lock\": {\"pin\": {\"t\": \"s\", \"v\": \"x\"}}}}")
        assertEquals(emptyMap<String, Map<String, Value>>(), sneaky!!.files)
    }

    @Test
    fun importReplacesSettingsButNeverHiddenAppsOrThePin() {
        val incoming = mapOf(
            "surface_style" to Value.S("Transparent"),
            AppVisibilityStore.PREF_HIDDEN to Value.S("com.evil/.X"),
            "hidden_pin_hash" to Value.S("0000"),
            AppVisibilityStore.PREF_EXCLUDED to Value.S("com.new/.B"),
        )
        val plan = SettingsBackup.plan(SettingsBackup.MAIN, main, incoming, hidden)
        assertEquals(Value.S("Transparent"), plan["surface_style"])
        assertFalse(AppVisibilityStore.PREF_HIDDEN in plan)
        assertFalse("hidden_pin_hash" in plan)
        assertFalse(HistoryStore.PREF_HISTORY in plan)
        // Settings missing from the file keep their current values.
        assertFalse("grid_columns_drawer" in plan)
        // The hidden app's history exclusion is kept.
        assertEquals(Value.S(AppVisibility.encode(setOf("com.new/.B", "com.secret/.Main"))), plan[AppVisibilityStore.PREF_EXCLUDED])
    }

    @Test
    fun importKeepsAHiddenAppsNameAndTags() {
        val current = mapOf("com.secret/.Main" to Value.S("Diary"), "com.other/.A" to Value.S("Mail"))
        val plan = SettingsBackup.plan("arcessa_app_names", current, mapOf("com.secret/.Main" to Value.S("Changed")), hidden)
        assertFalse("com.secret/.Main" in plan)
        // A name missing from the file keeps its current value.
        assertEquals(emptyMap<String, Value?>(), plan)
    }

    @Test
    fun protectedKeys() {
        assertTrue(SettingsBackup.isProtected("hidden_apps"))
        assertTrue(SettingsBackup.isProtected("some_pin"))
        assertTrue(SettingsBackup.isProtected(SettingsBackup.PREF_NOTICE_HIDDEN))
        assertFalse(SettingsBackup.isProtected("grid_columns_hidden_apps"))
        assertFalse(SettingsBackup.isProtected("surface_style"))
    }

    @Test
    fun aDamagedValueRefusesTheWholeFile() {
        assertNull(SettingsBackup.decode("""{"format": "arcessa-settings", "version": 1, "files": {"arcessa": {"a": {"t": "b", "v": true}, "b": {"t": "x", "v": 1}}}}"""))
        assertNull(SettingsBackup.decode("""{"format": "arcessa-settings", "version": 1, "files": {"arcessa": {"a": "plain"}}}"""))
        assertNull(SettingsBackup.decode("""{"format": "arcessa-settings", "version": 1, "files": {"arcessa": []}}"""))
        assertNull(SettingsBackup.decode("""{"format": "arcessa-settings", "version": 1, "files": {"arcessa": {"a": {"t": "set", "v": "no"}}}}"""))
    }

    @Test
    fun exportWritesTheBorderTheSettingsShow() {
        val border = SurfaceStyle.PREF_BORDER
        // A saved Border is exported as it is.
        assertEquals(Value.B(false), SettingsBackup.exportable(SettingsBackup.MAIN, mapOf("surface_style" to Value.S("Transparent"), border to Value.B(false)), hidden)[border])
        // Not saved yet: the file gets what the one-time migration would settle.
        assertEquals(Value.B(true), SettingsBackup.exportable(SettingsBackup.MAIN, mapOf("surface_style" to Value.S("Transparent")), hidden)[border])
        assertEquals(Value.B(false), SettingsBackup.exportable(SettingsBackup.MAIN, mapOf("surface_style" to Value.S("Dark")), hidden)[border])
    }

    @Test
    fun anImportedBorderWinsAndTheMigrationNeverFlipsIt() {
        val border = SurfaceStyle.PREF_BORDER
        fun afterImport(incoming: Map<String, Value>): Boolean {
            val plan = SettingsBackup.plan(SettingsBackup.MAIN, main, incoming, hidden)
            // What the next load sees: the Border is saved, so migrateBorder returns it unchanged.
            val saved = plan[border] as? Value.B
            assertTrue("Border left saved", saved != null)
            val style = (incoming["surface_style"] as? Value.S)?.v
            return SurfaceStyle.migrateBorder(saved?.v, style)
        }
        // The file's Border wins, even Transparent with Border off.
        assertFalse(afterImport(mapOf("surface_style" to Value.S("Transparent"), border to Value.B(false))))
        assertTrue(afterImport(mapOf("surface_style" to Value.S("Dark"), border to Value.B(true))))
        // A file from before Border existed is settled from its own style, not the current one.
        assertTrue(afterImport(mapOf("surface_style" to Value.S("Transparent"))))
        assertFalse(afterImport(mapOf("surface_style" to Value.S("Dark"))))
        // A main section with neither Border nor style says nothing about the look: the current Border stays.
        assertFalse(border in SettingsBackup.plan(SettingsBackup.MAIN, main, emptyMap(), hidden))
    }

    @Test
    fun missingPartsAndKeysKeepTheirCurrentValues() {
        val current = mapOf("com.other/.A" to Value.S("Mail"), "com.third/.C" to Value.S("Chat"))
        val plan = SettingsBackup.plan("arcessa_app_names", current, mapOf("com.other/.A" to Value.S("Email")), hidden)
        assertEquals(mapOf<String, Value?>("com.other/.A" to Value.S("Email")), plan)
        val settings = SettingsBackup.plan(SettingsBackup.MAIN, main, mapOf("left_handed" to Value.B(true)), hidden)
        assertEquals(mapOf<String, Value?>("left_handed" to Value.B(true)), settings)
        // A file with only the names section has no main section at all.
        val namesOnly = SettingsBackup.decode("""{"format": "arcessa-settings", "version": 1, "files": {"arcessa_app_names": {"com.other/.A": {"t": "s", "v": "Email"}}}}""")!!
        assertFalse(SettingsBackup.MAIN in namesOnly.files)
        assertEquals(SettingsBackup.ReadResult.Ok, SettingsBackup.check("""{"format": "arcessa-settings", "version": 1, "files": {"arcessa_app_names": {"com.other/.A": {"t": "s", "v": "Email"}}}}"""))
    }

    private fun file(main: String) = """{"format": "arcessa-settings", "version": 1, "files": {"arcessa": {$main}}}"""

    @Test
    fun everyKnownKeyHasItsStoredType() {
        assertEquals(SettingsBackup.Kind.S, SettingsBackup.expectedKind(SettingsBackup.MAIN, "surface_style"))
        assertEquals(SettingsBackup.Kind.B, SettingsBackup.expectedKind(SettingsBackup.MAIN, "surface_border"))
        assertEquals(SettingsBackup.Kind.I, SettingsBackup.expectedKind(SettingsBackup.MAIN, "grid_columns_drawer"))
        assertEquals(SettingsBackup.Kind.Set, SettingsBackup.expectedKind(SettingsBackup.MAIN, "search_apps_enabled"))
        assertEquals(SettingsBackup.Kind.S, SettingsBackup.expectedKind("arcessa_app_names", "com.other/.A"))
        assertNull(SettingsBackup.expectedKind("arcessa_tag_names", "other"))
        assertNull(SettingsBackup.expectedKind(SettingsBackup.MAIN, "made_up_key"))
        // The test fixture only uses real keys (apart from the protected ones) with their real types.
        for ((key, value) in main) {
            if (SettingsBackup.isProtected(key)) continue
            val kind = SettingsBackup.expectedKind(SettingsBackup.MAIN, key)
            if (key in setOf("last_check", "scale", "set_key")) assertNull(key, kind) else assertEquals(key, kind, SettingsBackup.kindOf(value))
        }
    }

    @Test
    fun aWrongTypeIsCaughtEvenWhenTheKeyIsNotStoredYet() {
        // surface_style stored as a yes/no would crash the next start's getString.
        val backup = SettingsBackup.decode(file(""""surface_style": {"t": "b", "v": true}"""))!!
        val value = backup.files[SettingsBackup.MAIN]!!["surface_style"]!!
        assertTrue(SettingsBackup.kindOf(value) != SettingsBackup.expectedKind(SettingsBackup.MAIN, "surface_style"))
    }

    @Test
    fun unknownKeysAreNeitherExportedNorImported() {
        val out = SettingsBackup.exportable(SettingsBackup.MAIN, main, hidden)
        assertFalse("last_check" in out)
        assertFalse("scale" in out)
        assertFalse("set_key" in out)
        val current = mapOf("made_up_key" to Value.S("keep"), "surface_style" to Value.S("Dark"))
        val plan = SettingsBackup.plan(SettingsBackup.MAIN, current, mapOf("other_made_up" to Value.I(1), "surface_style" to Value.S("Transparent")), hidden)
        assertFalse("made_up_key" in plan)
        assertFalse("other_made_up" in plan)
        assertEquals(Value.S("Transparent"), plan["surface_style"])
    }

    @Test
    fun deeplyNestedJsonIsRefusedInsteadOfCrashing() {
        val deep = "[".repeat(200_000) + "]".repeat(200_000)
        assertNull(SettingsBackup.decode(deep))
        val nested = """{"format": "arcessa-settings", "version": 1, "files": {"arcessa": {"links_json": """ +
            """{"t": "set", "v": """ + "[".repeat(100) + "]".repeat(100) + "}}}}"
        assertEquals(SettingsBackup.ReadResult.NotBackup, SettingsBackup.check(nested))
        // Real files, 4 deep, still read.
        assertEquals(SettingsBackup.ReadResult.Ok, SettingsBackup.check(file(""""surface_style": {"t": "s", "v": "Dark"}""")))
    }

    @Test
    fun aRemovedMaxHistoryIsDroppedAndAFileWithOnlyItStillImports() {
        // #84: history_max is no longer a setting, so it is dropped like an unknown key...
        assertNull(SettingsBackup.expectedKind(SettingsBackup.MAIN, "history_max"))
        val only = file(""""history_max": {"t": "i", "v": 30}""")
        // ...but a file whose only setting is history_max is not refused as empty: it imports as a no-op.
        assertEquals(SettingsBackup.ReadResult.Ok, SettingsBackup.check(only))
        val plan = SettingsBackup.plan(SettingsBackup.MAIN, main, SettingsBackup.decode(only)!!.files.getValue(SettingsBackup.MAIN), hidden)
        assertTrue(plan.toString(), plan.isEmpty())
        // A wrong type is dropped too, not refused.
        assertEquals(SettingsBackup.ReadResult.Ok, SettingsBackup.check(file(""""history_max": {"t": "s", "v": "lots"}""")))
        // Other files' history_max keys don't count.
        assertEquals(
            SettingsBackup.ReadResult.Empty,
            SettingsBackup.check("""{"format": "arcessa-settings", "version": 1, "files": {"arcessa_tag_names": {"history_max": {"t": "i", "v": 3}}}}"""),
        )
        // An older file with real settings beside it still imports those.
        val mixed = SettingsBackup.decode(file(""""history_max": {"t": "i", "v": 30}, "left_handed": {"t": "b", "v": true}"""))!!
        val mixedPlan = SettingsBackup.plan(SettingsBackup.MAIN, emptyMap(), mixed.files.getValue(SettingsBackup.MAIN), hidden)
        assertEquals(Value.B(true), mixedPlan["left_handed"])
        assertFalse("history_max" in mixedPlan)
        // Exports never write it again.
        assertFalse("history_max" in SettingsBackup.exportable(SettingsBackup.MAIN, mapOf("history_max" to Value.I(30)), hidden))
    }

    @Test
    fun aFileWithNoSettingsIsRejected() {
        assertEquals(SettingsBackup.ReadResult.Empty, SettingsBackup.check("""{"format": "arcessa-settings", "version": 1, "files": {}}"""))
        assertEquals(SettingsBackup.ReadResult.Empty, SettingsBackup.check(file("")))
        assertEquals(SettingsBackup.ReadResult.Empty, SettingsBackup.check(file(""""made_up_key": {"t": "s", "v": "x"}, "hidden_apps": {"t": "s", "v": "a"}""")))
        assertEquals(SettingsBackup.ReadResult.NotBackup, SettingsBackup.check("not json"))
    }

    @Test
    fun hiddenAppsAreStrippedFromFavoritesHomeLayoutAndSeenPackages() {
        val secret = "com.secret/.Main"
        val stored = mapOf(
            "favorites" to Value.S("app:com.other/.A\napp:$secret\n#empty"),
            "home_layout" to Value.S("app:com.other/.A\napp:$secret\nshortcut:com.secret/chat#0\n#page\napp:$secret"),
            "seen_launchable_packages" to Value.S("com.other#0\ncom.secret#0"),
        )
        val out = SettingsBackup.exportable(SettingsBackup.MAIN, stored, hidden, setOf("com.secret"))
        val text = SettingsBackup.encode(SettingsBackup.Backup("1.6.0", mapOf(SettingsBackup.MAIN to out)))
        assertFalse(text.contains("com.secret"))
        assertEquals(Value.S("app:com.other/.A\n#empty"), out["favorites"])
        assertEquals(Value.S("com.other#0"), out["seen_launchable_packages"])
    }

    @Test
    fun anImportKeepsTheHiddenAppsOwnDockAndHomeSlots() {
        val secret = "com.secret/.Main"
        val current = mapOf(
            "favorites" to Value.S("app:com.other/.A\napp:$secret"),
            "home_layout" to Value.S("app:$secret\napp:com.other/.A"),
            "seen_launchable_packages" to Value.S("com.other#0\ncom.secret#0"),
        )
        val incoming = mapOf(
            "favorites" to Value.S("app:com.new/.B\n#empty"),
            "home_layout" to Value.S("#empty\napp:com.new/.B"),
            "seen_launchable_packages" to Value.S("com.new#0\ncom.secret#0"),
        )
        val plan = SettingsBackup.plan(SettingsBackup.MAIN, current, incoming, hidden, setOf("com.secret"))
        assertEquals(Value.S("app:com.new/.B\napp:$secret"), plan["favorites"])
        assertEquals(Value.S("app:$secret\napp:com.new/.B"), plan["home_layout"])
        assertEquals(Value.S("com.new#0\ncom.secret#0"), plan["seen_launchable_packages"])
        // A file that names a hidden app can't place it.
        val sneaky = SettingsBackup.plan(SettingsBackup.MAIN, emptyMap(), mapOf("favorites" to Value.S("app:$secret")), hidden)
        assertEquals(Value.S("#empty"), sneaky["favorites"])
    }

    @Test fun importKeepsFolderTilesAndEmptiesMalformedOnes() {
        // #143: folder tiles ride in the home layout; one that names no valid tag can't be shown.
        val layout = HomeLayout.encode(listOf(listOf("folder:games", "folder:Not Clean", "app:com.a/.A#0")))
        val plan = SettingsBackup.plan(SettingsBackup.MAIN, emptyMap(), mapOf(SettingsBackup.PREF_HOME_LAYOUT to Value.S(layout)), emptySet())
        val written = (plan[SettingsBackup.PREF_HOME_LAYOUT] as Value.S).v
        assertEquals(listOf(listOf("folder:games", HomeLayout.EMPTY, "app:com.a/.A#0")), HomeLayout.decode(written))
    }

    @Test fun aFileWithoutTheHomeLayoutKeepsTheCurrentFolders() {
        val current = mapOf(SettingsBackup.PREF_HOME_LAYOUT to Value.S("folder:games"))
        assertFalse(SettingsBackup.PREF_HOME_LAYOUT in SettingsBackup.plan(SettingsBackup.MAIN, current, mapOf("surface_style" to Value.S("frost")), emptySet()))
    }
}
