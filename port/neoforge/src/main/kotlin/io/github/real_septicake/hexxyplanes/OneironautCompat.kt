package io.github.real_septicake.hexxyplanes

import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapBadCaster
import net.beholderface.oneironaut.casting.iotatypes.DimIota
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.phys.Vec3

internal object OneironautCompat : ConstMediaAction {
    override val argc = 0

    override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
        val player = env.castingEntity as? ServerPlayer ?: throw MishapBadCaster()
        val mark = PlaneTravel.mark(player) ?: PlaneTravel.fallback(player)
        return listOf(DimIota(mark.dimension), Vec3Iota(Vec3.atBottomCenterOf(mark.position)))
    }
}
