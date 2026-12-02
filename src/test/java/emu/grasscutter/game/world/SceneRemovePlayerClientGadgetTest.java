package emu.grasscutter.game.world;

import static org.junit.jupiter.api.Assertions.assertEquals;

import emu.grasscutter.game.entity.EntityClientGadget;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.systems.TestPlayers;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.SceneEntityDisappearNotifyOuterClass.SceneEntityDisappearNotify;
import emu.grasscutter.net.proto.VisionTypeOuterClass.VisionType;
import java.lang.reflect.Field;
import java.util.List;
import org.junit.jupiter.api.Test;
import sun.misc.Unsafe;

/** Abyss "Continue": the leaving player's own client gadgets must be removed on their client too. */
class SceneRemovePlayerClientGadgetTest {
    @Test
    void leavingPlayerIsToldToDropTheirOwnClientGadgets() throws Exception {
        var server = TestPlayers.server();
        var leaving = new TestPlayers.TestPlayer(server, 1);
        var staying = new TestPlayers.TestPlayer(server, 2);
        var scene = new TestWorld.TestScene(TestWorld.create(leaving), 33737, SceneType.SCENE_DUNGEON);
        scene.getPlayers().addAll(List.of(leaving, staying));

        var summon = gadget(scene, 101, leaving, 41010001);
        gadget(scene, 102, leaving, 70900345); // crystallize shard: the client keeps it
        gadget(scene, 103, staying, 41010001);

        scene.removePlayer(leaving);

        var disappear =
                leaving.sent.stream()
                        .filter(p -> p.getOpcode() == PacketOpcodes.SceneEntityDisappearNotify)
                        .toList();
        assertEquals(1, disappear.size());
        var notify = SceneEntityDisappearNotify.parseFrom(disappear.get(0).getData());
        assertEquals(VisionType.VisionType_VISION_REMOVE, notify.getDisappearType());
        assertEquals(List.of(summon.getId()), notify.getEntityListList());
        assertEquals(0, staying.sent.size());
    }

    private static EntityClientGadget gadget(Scene scene, int id, Player owner, int gadgetId)
            throws Exception {
        var field = Unsafe.class.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        var gadget =
                (EntityClientGadget)
                        ((Unsafe) field.get(null)).allocateInstance(EntityClientGadget.class);
        gadget.setId(id);
        set(gadget, "owner", owner);
        set(gadget, "gadgetId", gadgetId);
        scene.getEntities().put(id, gadget);
        return gadget;
    }

    private static void set(EntityClientGadget gadget, String name, Object value) throws Exception {
        Field field = EntityClientGadget.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(gadget, value);
    }
}
