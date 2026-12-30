package io.github.real_septicake.hexxyplanes

import net.minecraft.core.BlockPos
import net.minecraft.core.registries.Registries
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.world.level.ChunkPos
import net.minecraft.world.level.Level
import net.minecraft.world.phys.Vec3
import java.util.UUID

object PlaneGeometry {
    const val SIZE = 16
    val WORLD: ResourceKey<Level> = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("hexxyplanes", "hexplane"))

    fun chunkFromUUID(owner: UUID) = ChunkPos((owner.leastSignificantBits % 257).toInt(),
        (owner.mostSignificantBits % 257).toInt())

    fun interiorCoordinate(owner: UUID): BlockPos {
        val chunk = chunkFromUUID(owner)
        return BlockPos(chunk.minBlockX + 1, 1, chunk.minBlockZ + 1)
    }

    fun canSetExit(dimension: ResourceKey<Level>) = dimension != WORLD

    fun contains(owner: UUID, position: Vec3): Boolean {
        val chunk = chunkFromUUID(owner)
        return position.x >= chunk.minBlockX && position.x < chunk.minBlockX + SIZE &&
            position.z >= chunk.minBlockZ && position.z < chunk.minBlockZ + SIZE &&
            position.y >= 0 && position.y < SIZE
    }
}
