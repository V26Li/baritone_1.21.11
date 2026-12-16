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
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** A selection snapshot and a lazy chunk cursor for one mining job. */
final class MiningArea {
    private final ISelection[] selections;
    private int nextSelection;
    private Iterator<ChunkPos> chunks = Collections.emptyIterator();
    private ChunkPos current;
    private BlockPos approach;

    MiningArea(ISelection... selections) {
        if (selections.length == 0) {
            throw new IllegalArgumentException("Mining requires at least one selection");
        }
        this.selections = selections.clone();
        advance();
    }

    boolean contains(BlockPos pos) {
        return contains(pos.getX(), pos.getY(), pos.getZ());
    }

    boolean contains(int x, int y, int z) {
        for (ISelection selection : selections) {
            if (selection.aabb().contains(x, y, z)) {
                return true;
            }
        }
        return false;
    }

    private void advance() {
        while (!chunks.hasNext() && nextSelection < selections.length) {
            ISelection selection = selections[nextSelection++];
            chunks = ChunkPos.rangeClosed(new ChunkPos(selection.min()), new ChunkPos(selection.max())).iterator();
        }
        current = chunks.hasNext() ? chunks.next() : null;
    }

    /**
     * Scan one chunk per tick. Revisit it after each batch, so the goal count limit
     * cannot hide more ore. An unloaded chunk stays pending until we reach it.
     */
    List<BlockPos> scan(Predicate<ChunkPos> loaded, Function<ChunkPos, List<BlockPos>> scanner,
                        Function<List<BlockPos>, List<BlockPos>> prune) {
        approach = null;
        if (current == null) {
            return new ArrayList<>();
        }
        if (!loaded.test(current)) {
            ISelection selection = selections[nextSelection - 1];
            approach = new BlockPos(Math.max(current.getMinBlockX(), selection.min().x),
                    selection.min().y, Math.max(current.getMinBlockZ(), selection.min().z));
            return new ArrayList<>();
        }
        List<BlockPos> matches = scanner.apply(current).stream().filter(this::contains).collect(Collectors.toList());
        List<BlockPos> targets = prune.apply(matches);
        if (targets.isEmpty()) {
            advance();
        }
        return targets;
    }

    BlockPos approach() {
        return approach;
    }

    boolean finished() {
        return current == null;
    }
}
