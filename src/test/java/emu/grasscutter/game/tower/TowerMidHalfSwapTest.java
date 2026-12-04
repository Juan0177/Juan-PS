package emu.grasscutter.game.tower;

import static org.junit.jupiter.api.Assertions.*;

import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.server.game.GameServer;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.scheduler.ServerTaskScheduler;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import sun.misc.Unsafe;

/**
 * The 7.2 client kept the upper team when TowerMiddleLevelChangeTeamNotify (23124) reached it before
 * the team swap. The notify must wait for the swap, and must not go out when the swap does not run.
 */
class TowerMidHalfSwapTest {

    @Test
    void middleLevelNotifyWaitsForTheTeamSwap() throws Exception {
        var session = allocate(RecordingSession.class);
        var server = allocate(GameServer.class);
        field(GameServer.class, "scheduler").set(server, new ServerTaskScheduler());
        var player = allocate(RecordingPlayer.class);
        player.server = server;
        player.session = session;
        player.tower = new TowerManager(player);
        player.getTowerData().abyssTeamGuids =
                new ArrayList<>(List.of(List.of(1L, 2L), List.of(3L, 4L)));

        player.tower.mirrorTeamSetUp(1);

        assertTrue(session.sent.contains(PacketOpcodes.TowerCurLevelRecordChangeNotify));
        assertFalse(
                session.sent.contains(PacketOpcodes.TowerMiddleLevelChangeTeamNotify),
                "23124 went out before the team swap");

        // The swap aborts on an inactive session, so the HUD must not say "Second Half" either.
        field(TowerManager.class, "midHalfEarliestSwapMs").set(player.tower, 0L);
        var complete = TowerManager.class.getDeclaredMethod("completeMidHalfSwap");
        complete.setAccessible(true);
        complete.invoke(player.tower);

        assertFalse(player.tower.isMidHalfCutscenePending());
        assertFalse(session.sent.contains(PacketOpcodes.TowerMiddleLevelChangeTeamNotify));
    }

    private static Field field(Class<?> type, String name) throws Exception {
        var field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static <T> T allocate(Class<T> type) throws Exception {
        var unsafe = (Unsafe) field(Unsafe.class, "theUnsafe").get(null);
        return type.cast(unsafe.allocateInstance(type));
    }

    private static final class RecordingSession extends GameSession {
        private List<Integer> sent;

        RecordingSession() {
            super(null);
        }

        @Override
        public void send(BasePacket packet) {
            if (sent == null) sent = new ArrayList<>();
            sent.add(packet.getOpcode());
        }

        @Override
        public boolean isActive() {
            return false;
        }
    }

    private static final class RecordingPlayer extends Player {
        private GameServer server;
        private GameSession session;
        private TowerManager tower;

        @Override
        public GameServer getServer() {
            return server;
        }

        @Override
        public GameSession getSession() {
            return session;
        }

        @Override
        public TowerManager getTowerManager() {
            return tower;
        }
    }
}
