package io.github.real_septicake.hexxyplanes

import at.petrak.hexcasting.api.HexRegistries
import at.petrak.hexcasting.api.casting.ActionRegistryEntry
import at.petrak.hexcasting.api.casting.castables.Action
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.CastingEnvironmentComponent
import at.petrak.hexcasting.api.casting.math.HexDir
import at.petrak.hexcasting.api.casting.math.HexPattern
import net.minecraft.core.BlockPos
import net.minecraft.resources.Identifier
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.material.PushReaction
import net.minecraft.world.phys.Vec3
import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.ModList
import net.neoforged.fml.common.Mod
import net.neoforged.neoforge.registries.DeferredRegister
import java.util.UUID
import java.util.function.Supplier
import java.util.function.UnaryOperator

@Mod(Hexxyplanes.MOD_ID)
class Hexxyplanes(bus: IEventBus) {
    init {
        blocks.register(bus)
        items.register(bus)
        iotas.register(bus)
        val addOn = ModList.get().getModFileById("oneironaut")?.mods
            ?.firstOrNull { it.modId == "oneironaut" }
        if (addOn?.version?.toString() == "0.5.0+26.3.1") {
            action("exit_deconstruct", "dwawdaawwwa", OneironautCompat)
        }
        actions.register(bus)
        PlaneTravel.register(bus)
        CastingEnvironment.addCreateEventListener { env, _ -> env.addExtension(PlaneAmbit(env)) }
    }

    companion object {
        const val MOD_ID = "hexxyplanes"
        const val PLANE_SIZE = PlaneGeometry.SIZE

        @JvmStatic fun id(path: String) = Identifier.fromNamespaceAndPath(MOD_ID, path)
        @JvmStatic fun chunkFromUUID(uuid: UUID) = PlaneGeometry.chunkFromUUID(uuid)

        private val blocks = DeferredRegister.createBlocks(MOD_ID)
        private val items = DeferredRegister.createItems(MOD_ID)
        private val iotas = DeferredRegister.create(HexRegistries.IOTA_TYPE, MOD_ID)
        private val actions = DeferredRegister.create(HexRegistries.ACTION, MOD_ID)

        private fun barrierProperties() = BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_TILES)
            .strength(-1f, Blocks.BEDROCK.explosionResistance).pushReaction(PushReaction.IMMOVEABLE)
            .isValidSpawn { _, _, _, _ -> false }.noLootTable()

        @JvmField val BARRIER = blocks.registerBlock("barrier", ::PlaneBarrier, Supplier(::barrierProperties))
        @JvmField val BARRIER_SPAWN = blocks.registerBlock("barrier_spawn", ::PlaneBarrier, Supplier(::barrierProperties))

        init {
            items.registerSimpleBlockItem("barrier", BARRIER, UnaryOperator<Item.Properties> { it.fireResistant() })
            items.registerSimpleBlockItem("barrier_spawn", BARRIER_SPAWN, UnaryOperator<Item.Properties> { it.fireResistant() })
            iotas.register("plane") { -> PlaneIota.TYPE }
            action("get_plane", "dwawd", PlaneActions.reflection)
            action("plane_pos", "dwawdaqqwwqq", PlaneActions.position)
            action("enter_plane", "dwawdeewedwwqqqwwqq", PlaneActions.enter)
            action("plane_exit", "dwawdqaqwwwqaeqwq", PlaneActions.mark)
            action("exit_reveal", "dwawdqaqwwwqa", PlaneActions.reveal)
            action("plane_banish", "dwawddww", PlaneActions.banish)
        }

        private fun action(id: String, signature: String, action: Action) {
            actions.register(id) { -> ActionRegistryEntry(HexPattern.fromAngleString(signature, HexDir.NORTH_EAST), action) }
        }
    }
}

class PlaneBarrier(properties: Properties) : Block(properties) {
    override fun attack(state: BlockState, level: Level, pos: BlockPos, player: Player) {
        if (level is ServerLevel && level.dimension() == PlaneTravel.WORLD && player is ServerPlayer && !player.isCrouching) {
            PlaneTravel.returnToExit(level, player, player, true)
        }
    }
}

private class PlaneAmbit(private val env: CastingEnvironment) : CastingEnvironmentComponent.IsVecInRange {
    override fun getKey() = KEY

    override fun onIsVecInRange(vec: Vec3, current: Boolean): Boolean {
        val player = env.castingEntity as? ServerPlayer ?: return current
        if (env.world.dimension() != PlaneTravel.WORLD) return current
        return PlaneGeometry.contains(player.uuid, vec)
    }

    private companion object {
        val KEY = object : CastingEnvironmentComponent.Key<CastingEnvironmentComponent.IsVecInRange> {}
    }
}
