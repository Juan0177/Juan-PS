package emu.grasscutter.scripts;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.game.props.SceneType;
import org.junit.jupiter.api.Test;

final class SceneScriptGadgetSpawnTest {
    @Test
    void explicitQuestLuaDeathPreventsRespawnOfNormalGadgets() {
        // Q39403 removes normal (not oneoff/persistent) seal gadgets.
        assertFalse(SceneScriptManager.shouldSpawnGadget(false, true, false, false, false));
        assertFalse(SceneScriptManager.shouldSpawnGadget(false, true, true, true, false));
    }

    @Test
    void ordinaryDeathsRetainExistingSpawnAndOneoffRules() {
        assertTrue(SceneScriptManager.shouldSpawnGadget(false, false, false, false, true));
        assertFalse(SceneScriptManager.shouldSpawnGadget(false, false, true, true, true));
        assertTrue(SceneScriptManager.shouldSpawnGadget(false, false, true, true, false));
        assertFalse(SceneScriptManager.shouldSpawnGadget(true, false, false, false, false));
    }

    @Test
    void dungeonLuaKillsDoNotOutliveTheRun() {
        // Abyss 12-3 kills its start key 3001 in the second half; the next entry needs it back.
        assertFalse(SceneScriptManager.keepsScriptKills(SceneType.SCENE_DUNGEON));
        assertTrue(SceneScriptManager.keepsScriptKills(SceneType.SCENE_WORLD));
    }
}
