package io.github.real_septicake.hexxyplanes

import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getEntity
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import at.petrak.hexcasting.api.casting.mishaps.Mishap
import at.petrak.hexcasting.api.casting.mishaps.MishapBadCaster
import at.petrak.hexcasting.api.casting.mishaps.MishapBadLocation
import at.petrak.hexcasting.api.casting.mishaps.MishapImmuneEntity
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.misc.MediaConstants
import at.petrak.hexcasting.api.mod.HexTags
import at.petrak.hexcasting.api.utils.TreeList
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.item.DyeColor
import net.minecraft.world.phys.Vec3

internal object PlaneActions {
    private fun player(env: CastingEnvironment) = env.castingEntity as? ServerPlayer ?: throw MishapBadCaster()

    private fun plane(iota: Iota, depth: Int) = iota as? PlaneIota
        ?: throw MishapInvalidIota.ofType(iota, depth, "hexxyplanes:plane")

    val reflection = object : ConstMediaAction {
        override val argc = 0
        override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> =
            listOf((env.castingEntity as? ServerPlayer)?.let { PlaneIota(it.uuid, it.name.string) } ?: NullIota())
    }

    val position = object : ConstMediaAction {
        override val argc = 1
        override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> =
            listOf(Vec3Iota(Vec3.atLowerCornerOf(PlaneTravel.interiorCoordinate(plane(args[0], 0).owner))))
    }

    val enter = object : SpellAction {
        override val argc = 2
        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val owner = plane(args[0], 1).owner
            val target = args.getEntity(env.world, 1, argc)
            player(env)
            val world = env.world.server.getLevel(PlaneTravel.WORLD) ?: throw MishapBadLocation(target.position(), "bad_dimension")
            if (target.isPassenger || target.isVehicle || !target.canTeleport(target.level(), world) || target.type.builtInRegistryHolder().`is`(HexTags.Entities.CANNOT_TELEPORT)) {
                throw MishapImmuneEntity(target)
            }
            val price = if (target.level().dimension() == PlaneTravel.WORLD) 5 * MediaConstants.DUST_UNIT
                else 10 * MediaConstants.SHARD_UNIT
            return SpellAction.Result(object : RenderedSpell {
                override fun cast(env: CastingEnvironment) {
                    if (target.isAlive && target.canTeleport(target.level(), world)) PlaneTravel.enter(world, target, owner)
                }
            }, price, emptyList())
        }
    }

    val mark = object : SpellAction {
        override val argc = 1
        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val player = player(env)
            val request = args[0]
            val exit = when (request) {
                is NullIota -> null
                is Vec3Iota -> {
                    val pos = request.vec3
                    env.assertVecInRange(pos)
                    if (env.world.dimension() == PlaneTravel.WORLD) throw MishapBadLocation(pos, "bad_dimension")
                    ExitMark(env.world.dimension(), BlockPos(pos.x.toInt(), pos.y.toInt(), pos.z.toInt()))
                }
                else -> throw MishapInvalidIota.ofType(request, 0, "vector")
            }
            return SpellAction.Result(object : RenderedSpell {
                override fun cast(env: CastingEnvironment) { PlaneTravel.setMark(player, exit) }
            }, 3 * MediaConstants.SHARD_UNIT, emptyList())
        }
    }

    val reveal = object : ConstMediaAction {
        override val argc = 0
        override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
            val mark = PlaneTravel.mark(player(env))
            env.printMessage(Component.literal(if (mark == null) "Current exit is: Spawn"
                else "Current exit is:\n- Dimension: ${mark.dimension.identifier()}\n- Position: ${mark.position.toShortString()}"))
            return emptyList()
        }
    }

    val banish = object : SpellAction {
        override val argc = 1
        override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
            val caster = player(env)
            if (env.world.dimension() != PlaneTravel.WORLD) throw NotInPlane()
            val entity = args.getEntity(env.world, 0, argc)
            env.assertEntityInRange(entity)
            val owner = entity as? ServerPlayer ?: caster
            if (PlaneTravel.destination(env.world, owner, entity) == null) throw MishapBadLocation(entity.position(), "bad_dimension")
            return SpellAction.Result(object : RenderedSpell {
                override fun cast(env: CastingEnvironment) { PlaneTravel.returnToExit(env.world, owner, entity, true) }
            }, if (entity === caster) 0 else 5 * MediaConstants.SHARD_UNIT, emptyList())
        }
    }

    private class NotInPlane : Mishap() {
        override fun accentColor(env: CastingEnvironment, errorCtx: Context) = dyeColor(DyeColor.GRAY)
        override fun errorMessage(env: CastingEnvironment, errorCtx: Context) = error("not_in_hexplane")
        override fun execute(env: CastingEnvironment, errorCtx: Context, stack: TreeList<Iota>) = stack
    }
}
