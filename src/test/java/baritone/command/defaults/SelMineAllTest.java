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

package baritone.command.defaults;

import baritone.api.command.exception.CommandException;
import baritone.command.argument.ArgConsumer;
import baritone.command.argument.CommandArguments;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.*;

public class SelMineAllTest {
    @BeforeClass
    public static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    public void coversVanillaOresDebrisAndCalciteExactlyOnce() {
        Set<Block> expected = new HashSet<>(List.of(Blocks.ANCIENT_DEBRIS, Blocks.CALCITE));
        BuiltInRegistries.BLOCK.forEach(block -> {
            if (BuiltInRegistries.BLOCK.getKey(block).getPath().endsWith("_ore")) {
                expected.add(block);
            }
        });
        assertEquals(20, expected.size());
        assertEquals(expected, new HashSet<>(SelCommand.ALL_ORES));
        assertEquals(expected.size(), SelCommand.ALL_ORES.size());
    }

    private List<String> complete(String input) throws CommandException {
        return SelCommand.completeMine(new ArgConsumer(null, CommandArguments.from(input, true))).toList();
    }

    @Test
    public void completesAllAsAnAlternativeToExplicitBlocks() throws CommandException {
        assertTrue(complete("al").contains("all"));
        assertTrue(complete("64 al").contains("all"));
        assertTrue(complete("all ").isEmpty());
        assertTrue(complete("12 ALL ").isEmpty());
        assertTrue(complete("deepslate_dia").contains("minecraft:deepslate_diamond_ore"));
        assertFalse(complete("dia").contains("all"));
    }
}
