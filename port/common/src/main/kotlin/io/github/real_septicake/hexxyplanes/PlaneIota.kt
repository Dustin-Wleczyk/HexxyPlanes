package io.github.real_septicake.hexxyplanes

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.ChatFormatting
import net.minecraft.core.UUIDUtil
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.chat.Component
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import java.util.UUID

class PlaneIota(val owner: UUID, val ownerName: String) : Iota({ TYPE }) {
    override fun isTruthy(env: CastingEnvironment?) = true
    override fun toleratesOther(that: Iota) = that is PlaneIota && owner == that.owner
    override fun hashCode() = owner.hashCode()
    override fun display(): Component = Component.translatable("hexxyplanes.tooltip.hexplane")
        .append(" (").append(Component.literal(ownerName).withStyle(ChatFormatting.AQUA))
        .append(")").withStyle(ChatFormatting.DARK_GREEN)

    companion object {
        @JvmField
        val TYPE: IotaType<PlaneIota> = object : IotaType<PlaneIota>() {
            override fun color() = 0x52dd7c
            override fun codec() = RecordCodecBuilder.mapCodec<PlaneIota> { builder ->
                builder.group(UUIDUtil.CODEC.fieldOf("uuid").forGetter(PlaneIota::owner),
                    Codec.STRING.fieldOf("name").forGetter(PlaneIota::ownerName)).apply(builder, ::PlaneIota)
            }
            override fun streamCodec(): StreamCodec<RegistryFriendlyByteBuf, PlaneIota> = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, PlaneIota::owner, ByteBufCodecs.STRING_UTF8, PlaneIota::ownerName, ::PlaneIota)
        }
    }
}
