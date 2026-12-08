package com.example.server

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.server.characters.CharacterAuthResult
import com.example.server.characters.CharacterFileManager
import com.example.server.model.*
import com.example.server.network.ClientPacket
import com.example.server.network.FirestoreManager
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CharacterPersistenceRobolectricTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun createCharacter_createsJsonInsideServerCharactersFolder_andEnforcesCredentials() {
        val baseDir = tempFolder.newFolder("rsps_root")
        val manager = CharacterFileManager(baseDir)

        val expectedDir = File(File(baseDir, "server"), "characters")
        assertTrue("server/characters directory must exist", expectedDir.exists() && expectedDir.isDirectory)

        val regResult = manager.createCharacter("EldergenHero", "secret123", GameMode.PG_13_ADVENTURE)
        assertTrue(regResult is CharacterAuthResult.Success)

        val expectedFile = File(expectedDir, "eldergenhero.json")
        assertTrue("Character file must be created immediately inside server/characters/", expectedFile.exists())

        // Duplicate account must fail
        val dupResult = manager.createCharacter("EldergenHero", "otherpass", GameMode.MATURE_18_PLUS)
        assertTrue(dupResult is CharacterAuthResult.Error)

        // Wrong password must fail
        val wrongPass = manager.authenticateCharacter("EldergenHero", "wrongpass")
        assertTrue(wrongPass is CharacterAuthResult.Error)

        // Correct credentials must succeed
        val validLogin = manager.authenticateCharacter("EldergenHero", "secret123")
        assertTrue(validLogin is CharacterAuthResult.Success)
        assertEquals("EldergenHero", (validLogin as CharacterAuthResult.Success).saveFile.username)
    }

    @Test
    fun saveAndReloadCharacter_preservesFullProgressAcrossSessions() {
        val baseDir = tempFolder.newFolder("rsps_save_test")
        val manager = CharacterFileManager(baseDir)

        val reg = manager.createCharacter("EldergenLegend", "pass9999", GameMode.MATURE_18_PLUS) as CharacterAuthResult.Success
        val modifiedSkills = reg.saveFile.skills.toMutableMap().apply {
            val wcXp = XpCurve.xpForLevel(25) + 120L
            this[SkillType.WOODCUTTING] = SkillProgress(SkillType.WOODCUTTING, 25, 25, wcXp)
        }
        val modified = reg.saveFile.copy(
            x = 4.5f,
            y = -30.5f,
            hp = 85,
            gold = 4200L,
            combatStyle = CombatStyle.AGGRESSIVE,
            skills = modifiedSkills,
            quest = reg.saveFile.quest.copy(state = QuestState.IN_PROGRESS, logsGathered = 2, guardsDefeated = 1),
            houseState = reg.saveFile.houseState.copy(hasAltar = true, isGildedAltar = true, hasLarder = true)
        )
        manager.saveCharacter(modified)

        val reloaded = manager.authenticateCharacter("EldergenLegend", "pass9999") as CharacterAuthResult.Success
        val save = reloaded.saveFile
        assertEquals(4.5f, save.x, 0.001f)
        assertEquals(-30.5f, save.y, 0.001f)
        assertEquals(85, save.hp)
        assertEquals(4200L, save.gold)
        assertEquals(CombatStyle.AGGRESSIVE, save.combatStyle)
        assertEquals(25, save.skills[SkillType.WOODCUTTING]?.baseLevel)
        assertEquals(QuestState.IN_PROGRESS, save.quest.state)
        assertEquals(2, save.quest.logsGathered)
        assertTrue(save.houseState.hasAltar)
        assertTrue(save.houseState.isGildedAltar)
        assertTrue(save.houseState.hasLarder)
    }

    @Test
    fun serverSource_immediateCreationAndUnexpectedDisconnect_persistProgressWithoutLogout() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setApplicationId("1:1234567890:android:abcdef123456")
                    .setApiKey("AIzaSyDummyKeyForRobolectricTestOnly12345")
                    .setProjectId("test-rsps-project")
                    .build()
            )
        }

        val baseDir = tempFolder.newFolder("rsps_disconnect")
        val manager = CharacterFileManager(baseDir)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val server = RspsServerSource(scope, FirestoreManager(), manager)

            // File must exist immediately upon registerAccount (before logout or activateWorldSession)
            val acc = server.registerAccount("DropTester", "drop1234", GameMode.PG_13_ADVENTURE)
            assertTrue(acc is CharacterAuthResult.Success)
            val savedFile = File(manager.charactersDir, "droptester.json")
            assertTrue("Character file must be written immediately on account creation", savedFile.exists())

            // Mutate player position & combat style, then simulate random internet drop (without calling logout)
            server.handlePacket(ClientPacket.SetCombatStylePacket(CombatStyle.AGGRESSIVE))
            server.handlePacket(ClientPacket.SwitchGameModePacket(GameMode.MATURE_18_PLUS))
            server.handleDisconnect("Internet connection dropped", endSession = false)

            // Read directly from disk with a fresh server/manager instance to simulate full reconnect after drop
            val freshManager = CharacterFileManager(baseDir)
            val loaded = freshManager.authenticateCharacter("DropTester", "drop1234") as CharacterAuthResult.Success
            assertEquals(CombatStyle.AGGRESSIVE, loaded.saveFile.combatStyle)
            assertEquals(GameMode.MATURE_18_PLUS, loaded.saveFile.gameMode)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun serverSource_multiAccountSwitch_persistsAndRestoresEachAccountIndependently() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setApplicationId("1:1234567890:android:abcdef123456")
                    .setApiKey("AIzaSyDummyKeyForRobolectricTestOnly12345")
                    .setProjectId("test-rsps-project")
                    .build()
            )
        }

        val baseDir = tempFolder.newFolder("rsps_multi_account")
        val manager = CharacterFileManager(baseDir)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val server = RspsServerSource(scope, FirestoreManager(), manager)

            // Account 1 registers, switches style, deposits inventory to bank, logs out
            val acc1 = server.registerAccount("PlayerOne", "alpha123", GameMode.PG_13_ADVENTURE)
            assertTrue(acc1 is CharacterAuthResult.Success)
            server.handlePacket(ClientPacket.SetCombatStylePacket(CombatStyle.DEFENSIVE))
            server.handlePacket(ClientPacket.BankDepositAllPacket)
            assertTrue(server.bankItems.value.sumOf { it.quantity } > 34)
            server.logoutAndSave()

            // Account 2 registers cleanly with fresh starter bank & Accurate combat style
            val acc2 = server.registerAccount("PlayerTwo", "beta4567", GameMode.MATURE_18_PLUS)
            assertTrue(acc2 is CharacterAuthResult.Success)
            assertEquals("PlayerTwo", server.currentPlayer.value.name)
            assertEquals(CombatStyle.ACCURATE, server.combatStyle.value)
            assertEquals(1, server.inventory.value.count { it.item?.id == ItemCatalog.BRONZE_SCIMITAR.id })
            server.logoutAndSave()

            // Verify both files physically exist inside server/characters/
            assertTrue(File(manager.charactersDir, "playerone.json").exists())
            assertTrue(File(manager.charactersDir, "playertwo.json").exists())

            // Re-login as Account 1 and verify saved state is restored
            val relogin1 = server.authenticateAccount("PlayerOne", "alpha123", GameMode.PG_13_ADVENTURE)
            assertTrue(relogin1 is CharacterAuthResult.Success)
            assertEquals("PlayerOne", server.currentPlayer.value.name)
            assertEquals(CombatStyle.DEFENSIVE, server.combatStyle.value)
            assertTrue(server.inventory.value.all { it.item == null })
            assertTrue(server.bankItems.value.any { it.item.id == ItemCatalog.SHARK.id && it.quantity >= 15 })
        } finally {
            scope.cancel()
        }
    }
}
