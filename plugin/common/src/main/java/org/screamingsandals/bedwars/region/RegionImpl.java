/*
 * Copyright (C) 2025 ScreamingSandals
 *
 * This file is part of Screaming BedWars.
 *
 * Screaming BedWars is free software: you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Screaming BedWars is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Screaming BedWars. If not, see <https://www.gnu.org/licenses/>.
 */

package org.screamingsandals.bedwars.region;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.screamingsandals.bedwars.api.Region;
import org.screamingsandals.bedwars.utils.BedUtils;
import org.screamingsandals.lib.api.types.server.BlockHolder;
import org.screamingsandals.lib.api.types.server.BlockPlacementHolder;
import org.screamingsandals.lib.api.types.server.BlockSnapshotHolder;
import org.screamingsandals.lib.api.types.server.ChunkHolder;
import org.screamingsandals.lib.api.types.server.LocationHolder;
import org.screamingsandals.lib.block.BlockPlacement;
import org.screamingsandals.lib.block.Block;
import org.screamingsandals.lib.world.Location;
import org.screamingsandals.lib.world.chunk.Chunk;
import org.screamingsandals.lib.block.snapshot.BlockSnapshot;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class RegionImpl implements Region {
    // LinkedHashSet keeps the regen() iteration order while making contains() O(1);
    // these are checked on every block place/break/flow event
    private final Set<Location> builtBlocks = new LinkedHashSet<>();
    private Set<Location> originalBlocksWaterlogged = new LinkedHashSet<>();
    private final Map<Location, BlockSnapshot> brokenOriginalBlocks = new HashMap<>();

    public boolean isLocationModifiedDuringGame(Location loc) {
        return builtBlocks.contains(loc);
    }

    public boolean isOriginalBlockWaterlogged(Location loc) {
        return originalBlocksWaterlogged.contains(loc);
    }

    public void setOriginalBlockWaterlogged(Location loc, boolean value) {
        if (value) {
            originalBlocksWaterlogged.add(loc);
        } else {
            originalBlocksWaterlogged.remove(loc);
        }
    }

    public boolean isOriginalBlockStored(@NotNull Location loc) {
        return brokenOriginalBlocks.containsKey(loc);
    }

    public void putOriginalBlock(Location loc, BlockSnapshot block) {
        brokenOriginalBlocks.put(loc, block);
    }

    public void putOriginalBlockIfAbsent(@NotNull Location loc, @NotNull BlockSnapshot block) {
        if (brokenOriginalBlocks.containsKey(loc)) {
            return;
        }
        brokenOriginalBlocks.put(loc, block);
    }

    public void addBuiltDuringGame(Location loc) {
        builtBlocks.add(loc);
    }

    public void removeBlockBuiltDuringGame(Location loc) {
        builtBlocks.remove(loc);
    }

    public boolean isLiquid(Block material) {
        return material.isSameType("water", "lava");
    }

    public boolean isBedBlock(BlockSnapshot block) {
        return BedUtils.isBedBlock(block.block());
    }

    public void regen() {
        for (var block : builtBlocks) {
            var chunk = block.getChunk();
            if (!chunk.isLoaded()) {
                chunk.load();
            }
            block.getBlock().block(Block.air());
        }
        builtBlocks.clear();
        for (var block : brokenOriginalBlocks.entrySet()) {
            var chunk = block.getKey().getChunk();
            if (!chunk.isLoaded()) {
                chunk.load();
            }
            block.getValue().updateBlock(true, false);
        }
        brokenOriginalBlocks.clear();
        originalBlocksWaterlogged.clear();
    }

    public boolean isBedHead(BlockSnapshot block) {
        return isBedBlock(block) && "head".equals(block.block().get("part"));
    }

    public boolean isDoorBlock(BlockSnapshot block) {
        return block.block().is("#doors");
    }

    public boolean isDoorBottomBlock(BlockSnapshot block) {
        var type = block.block();
        return type.is("#doors") && "lower".equals(type.get("half"));
    }

    public BlockPlacement getBedNeighbor(BlockPlacement head) {
        return BedUtils.getBedNeighbor(head);
    }

    public boolean isChunkUsed(Chunk chunk) {
        if (chunk == null) {
            return false;
        }
        for (var loc : builtBlocks) {
            if (chunk.equals(loc.getChunk())) {
                return true;
            }
        }
        for (var loc : brokenOriginalBlocks.keySet()) {
            if (chunk.equals(loc.getChunk())) {
                return true;
            }
        }
        return false;
    }

    @Override
    @ApiStatus.Obsolete
    public boolean isLocationModifiedDuringGame(LocationHolder loc) {
        return isLocationModifiedDuringGame(loc.as(Location.class));
    }

    @Override
    public boolean isOriginalBlockWaterlogged(LocationHolder loc) {
        return isOriginalBlockWaterlogged(loc.as(Location.class));
    }

    @Override
    public void setOriginalBlockWaterlogged(LocationHolder loc, boolean value) {
        setOriginalBlockWaterlogged(loc.as(Location.class), value);
    }

    @Override
    @ApiStatus.Obsolete
    public boolean isStoredForRollback(@NotNull LocationHolder loc) {
        return isOriginalBlockStored(loc.as(Location.class));
    }

    @Override
    @ApiStatus.Obsolete
    public void markForRollback(LocationHolder loc, BlockSnapshotHolder blockSnapshot) {
        putOriginalBlock(loc.as(Location.class), blockSnapshot.as(BlockSnapshot.class));
    }

    @Override
    @ApiStatus.Obsolete
    public void addBuiltDuringGame(LocationHolder loc) {
        addBuiltDuringGame(loc.as(Location.class));
    }

    @Override
    @ApiStatus.Obsolete
    public void removeBuiltDuringGame(LocationHolder loc) {
        removeBlockBuiltDuringGame(loc.as(Location.class));
    }

    @Override
    @ApiStatus.Obsolete
    public boolean isLiquid(BlockHolder blockHolder) {
        return isLiquid(blockHolder.as(Block.class));
    }

    @Override
    @ApiStatus.Obsolete
    public boolean isBedBlock(BlockSnapshotHolder blockSnapshot) {
        return isBedBlock(blockSnapshot.as(BlockSnapshot.class));
    }

    @Override
    @ApiStatus.Obsolete
    public boolean isBedHead(BlockSnapshotHolder blockSnapshot) {
        return isBedHead(blockSnapshot.as(BlockSnapshot.class));
    }

    @Override
    @ApiStatus.Obsolete
    public BlockPlacement getBedNeighbor(BlockPlacementHolder blockHead) {
        return getBedNeighbor(blockHead.as(BlockPlacement.class));
    }

    @Override
    @ApiStatus.Obsolete
    public boolean isChunkUsed(ChunkHolder chunk) {
        return isChunkUsed(chunk.as(Chunk.class));
    }

    @Override
    @ApiStatus.Obsolete
    public boolean isDoorBlock(BlockSnapshotHolder blockSnapshot) {
        return isDoorBlock(blockSnapshot.as(BlockSnapshot.class));
    }

    @Override
    @ApiStatus.Obsolete
    public boolean isDoorBottomBlock(BlockSnapshotHolder blockSnapshot) {
        return isDoorBottomBlock(blockSnapshot.as(BlockSnapshot.class));
    }
}
