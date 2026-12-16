/*
 * This file is part of Baritone.
 *
 * Baritone is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Baritone is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Baritone.  If not, see <https://www.gnu.org/licenses/>.
 */

package baritone.process;

import baritone.api.selection.ISelection;
import baritone.api.utils.BetterBlockPos;
import baritone.selection.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static org.junit.Assert.*;

public class MiningAreaTest {
    @Test(expected = IllegalArgumentException.class)
    public void emptySelectionNeverMeansUnbounded() {
        new MiningArea();
    }

    @Test
    public void snapshotUsesInclusiveUnionWithoutFillingGaps() {
        BetterBlockPos point = new BetterBlockPos(14, -30, 16);
        ISelection[] selections = {
                new Selection(new BetterBlockPos(0, -20, 2), new BetterBlockPos(-3, -23, -1)),
                new Selection(point, point)
        };
        MiningArea area = new MiningArea(selections);
        selections[0] = selections[1];
        assertTrue(area.contains(-3, -23, -1));
        assertTrue(area.contains(0, -20, 2));
        assertTrue(area.contains(point));
        assertFalse(area.contains(-1, -24, 0));
        assertFalse(area.contains(0, -19, 2));
        assertFalse(area.contains(1, -20, 2));
        assertFalse(area.contains(0, -20, 3));
        assertFalse(area.contains(7, -22, 5));
    }

    @Test
    public void unloadedChunksStayPendingAndEmptyChunksFinish() {
        MiningArea area = new MiningArea(new Selection(new BetterBlockPos(-17, 5, -1), new BetterBlockPos(0, 6, 0)));
        List<ChunkPos> visited = new ArrayList<>();
        Function<ChunkPos, List<BlockPos>> scan = chunk -> {
            visited.add(chunk);
            return List.of();
        };
        area.scan(chunk -> false, scan, Function.identity());
        assertTrue(visited.isEmpty());
        assertTrue(area.contains(area.approach()));
        assertFalse(area.finished());
        for (int i = 0; i < 6; i++) {
            area.scan(chunk -> true, scan, Function.identity());
        }
        assertNull(area.approach());
        assertTrue(area.finished());
        assertEquals(6, visited.stream().distinct().count());
        assertTrue(visited.contains(new ChunkPos(-2, -1)));
        assertTrue(visited.contains(new ChunkPos(0, 0)));
    }

    @Test
    public void filtersBeforeLimitingAndRescansAfterMining() {
        MiningArea area = new MiningArea(new Selection(new BetterBlockPos(1, 10, 1), new BetterBlockPos(3, 12, 3)));
        BlockPos first = new BlockPos(1, 10, 1);
        BlockPos last = new BlockPos(3, 12, 3);
        List<BlockPos> world = new ArrayList<>(List.of(new BlockPos(1, 9, 1), new BlockPos(4, 11, 1), first, last));
        Function<List<BlockPos>, List<BlockPos>> limit = hits -> hits.stream().limit(1).toList();
        for (BlockPos pos : List.of(first, last)) {
            assertEquals(List.of(pos), area.scan(chunk -> true, chunk -> world, limit));
            assertFalse(area.finished());
            world.remove(pos);
        }
        assertTrue(area.scan(chunk -> true, chunk -> world, limit).isEmpty());
        assertTrue(area.finished());
        assertEquals(2, world.size());
    }
}
