package io.github.real_septicake.hexxyplanes

import net.minecraft.core.BlockPos
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.NbtOps
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.Entity
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.portal.TeleportTransition
import net.minecraft.world.phys.Vec3
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.attachment.AttachmentType
import net.neoforged.neoforge.registries.DeferredRegister
import net.neoforged.neoforge.registries.NeoForgeRegistries
import java.util.Optional
import java.util.UUID
import java.util.function.Supplier

object PlaneTravel {
    @JvmField val WORLD = PlaneGeometry.WORLD

    private val attachments = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Hexxyplanes.MOD_ID)
    private val exitData = attachments.register("exit") { ->
        AttachmentType.builder(Supplier { Optional.empty<ExitMark>() })
            .serialize(ExitMark.CODEC.optionalFieldOf("exit")) { it.isPresent }.copyOnDeath().build()
    }

    fun register(bus: IEventBus) = attachments.register(bus)
    @JvmStatic fun mark(player: ServerPlayer): ExitMark? = player.getData(exitData).orElse(null)
    @JvmStatic fun setMark(player: ServerPlayer, mark: ExitMark?) {
        if (mark == null) player.removeData(exitData)
        else if (PlaneGeometry.canSetExit(mark.dimension)) player.setData(exitData, Optional.of(mark))
    }

    @JvmStatic
    fun restoreOriginalMark(player: ServerPlayer, components: CompoundTag?, capabilities: CompoundTag?): Boolean {
        if (mark(player) != null) return true
        val fabric = components?.getCompound("hexxyplanes:exit")?.orElse(null)?.get("exit")
        val forge = capabilities?.get("hexxyplanes:exit")
        val marks = listOfNotNull(fabric, forge).mapNotNull {
            ExitMark.CODEC.parse(NbtOps.INSTANCE, it).result().orElse(null)
        }.distinct()
        val original = marks.singleOrNull() ?: return false
        if (!PlaneGeometry.canSetExit(original.dimension)) return false
        val destination = player.level().server.getLevel(original.dimension) ?: return false
        if (destination.isOutsideBuildHeight(original.position) || !destination.worldBorder.isWithinBounds(original.position)) {
            return false
        }
        setMark(player, original)
        return true
    }

    fun interiorCoordinate(owner: UUID): BlockPos {
        return PlaneGeometry.interiorCoordinate(owner)
    }

    fun enter(world: ServerLevel, target: Entity, owner: UUID) {
        val chunk = Hexxyplanes.chunkFromUUID(owner)
        world.getChunk(chunk.x(), chunk.z())
        val barrier = Hexxyplanes.BARRIER.get()
        val spawn = Hexxyplanes.BARRIER_SPAWN.get()
        val last = Hexxyplanes.PLANE_SIZE - 1
        for (x in 0..last) for (y in 0..last) for (z in 0..last) {
            val pos = BlockPos(chunk.minBlockX + x, y, chunk.minBlockZ + z)
            if (x == 0 || x == last || y == 0 || y == last || z == 0 || z == last) {
                world.setBlock(pos, barrier.defaultBlockState(), Block.UPDATE_ALL)
            } else {
                val old = world.getBlockState(pos)
                if (old.`is`(barrier) || old.`is`(spawn)) world.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL)
            }
        }
        val arrival = interiorCoordinate(owner)
        world.setBlock(arrival.below(), spawn.defaultBlockState(), Block.UPDATE_ALL)
        world.destroyBlock(arrival, true)
        world.destroyBlock(arrival.above(), true)
        move(target, world, Vec3.atBottomCenterOf(arrival), -45f)
    }

    @JvmName("fallback\$hexxyplanes")
    internal fun fallback(player: ServerPlayer): ExitMark {
        val respawn = player.respawnConfig?.respawnData()
        val server = player.level().server
        val level = respawn?.dimension()?.takeUnless { !PlaneGeometry.canSetExit(it) }?.let(server::getLevel)
        return if (level != null) ExitMark(level.dimension(), respawn.pos())
            else ExitMark(Level.OVERWORLD, server.overworld().respawnData.pos())
    }

    internal data class Destination(val level: ServerLevel, val position: Vec3, val yaw: Float)

    @JvmName("destination\$hexxyplanes")
    internal fun destination(world: ServerLevel, player: ServerPlayer, target: Entity, warn: Boolean = false): Destination? {
        val explicit = mark(player)
        val fallback = player.respawnConfig?.respawnData()
        val server = world.server
        if (explicit == null && fallback?.dimension() == WORLD && warn) {
            player.sendSystemMessage(Component.translatable("hexxyplanes.error.bad_respawn"))
        }
        val mark = explicit ?: fallback(player)
        val destination = server.getLevel(mark.dimension) ?: return null
        if (!PlaneGeometry.canSetExit(destination.dimension()) || !target.canTeleport(world, destination)) return null
        val block = mark.position
        val pos = if (target is ServerPlayer) Vec3.atBottomCenterOf(block) else Vec3.atLowerCornerOf(block)
        if (destination.isOutsideBuildHeight(block) || !destination.worldBorder.isWithinBounds(block)) return null
        destination.getChunkAt(block)
        if (!destination.noCollision(target, target.boundingBox.move(pos.subtract(target.position())))) return null
        return Destination(destination, pos, if (explicit == null) fallback?.yaw() ?: 0f else 0f)
    }

    fun returnToExit(world: ServerLevel, owner: ServerPlayer, target: Entity, warn: Boolean = false) {
        val destination = destination(world, owner, target, warn) ?: return
        move(target, destination.level, destination.position, destination.yaw)
    }

    private fun move(target: Entity, world: ServerLevel, pos: Vec3, yaw: Float) {
        target.teleport(TeleportTransition(world, pos, Vec3.ZERO, yaw, 0f, TeleportTransition.DO_NOTHING))
    }
}
