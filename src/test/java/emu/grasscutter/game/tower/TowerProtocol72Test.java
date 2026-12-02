package emu.grasscutter.game.tower;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.protobuf.UnknownFieldSet;
import emu.grasscutter.net.proto.TowerCurLevelRecordChangeNotifyOuterClass.TowerCurLevelRecordChangeNotify;
import emu.grasscutter.net.proto.TowerLevelEndNotifyOuterClass.TowerLevelEndNotify;
import emu.grasscutter.server.packet.send.PacketTowerCurLevelRecordChangeNotify;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The 7.2 client reads these tower fields at 3/8 and 10/5; at the old 20000/20001 it read 0. */
class TowerProtocol72Test {
    @Test
    void curLevelRecordCarriesFloorAndChamberAtTheClientNumbers() throws Exception {
        var data = new PacketTowerCurLevelRecordChangeNotify(12, 2, true, null).getData();
        var record = TowerCurLevelRecordChangeNotify.parseFrom(data).getCurLevelRecord();
        assertEquals(12, record.getCurFloorId());
        assertEquals(2, record.getCurLevelIndex());

        var wire = UnknownFieldSet.parseFrom(record.toByteArray()).asMap();
        assertEquals(12L, wire.get(8).getVarintList().get(0));
        assertEquals(2L, wire.get(3).getVarintList().get(0));
    }

    @Test
    void levelEndNotifyCarriesContinueStateAndNextFloorAtTheClientNumbers() throws Exception {
        var notify = TowerLevelEndNotify.newBuilder().setContinueState(2).setNextFloorId(13).build();
        var wire = UnknownFieldSet.parseFrom(notify.toByteArray()).asMap();
        assertEquals(Set.of(10, 5), wire.keySet());
        assertEquals(2L, wire.get(10).getVarintList().get(0));
        assertEquals(13L, wire.get(5).getVarintList().get(0));
    }
}
