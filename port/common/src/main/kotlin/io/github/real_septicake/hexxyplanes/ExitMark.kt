package io.github.real_septicake.hexxyplanes

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.core.BlockPos
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceKey
import net.minecraft.world.level.Level

data class ExitMark(val dimension: ResourceKey<Level>, val position: BlockPos) {
    companion object {
        val CODEC: Codec<ExitMark> = RecordCodecBuilder.create { builder ->
            builder.group(ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(ExitMark::dimension),
                BlockPos.CODEC.fieldOf("position").forGetter(ExitMark::position)).apply(builder, ::ExitMark)
        }
    }
}
