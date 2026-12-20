package studio.sniffa.hideandseek.client.render

import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.textures.AddressMode
import com.mojang.blaze3d.textures.FilterMode
import com.mojang.blaze3d.textures.GpuSampler
import java.util.OptionalDouble

object Samplers {

    val nearest: GpuSampler by lazy { clamped(FilterMode.NEAREST) }

    val linear: GpuSampler by lazy { clamped(FilterMode.LINEAR) }

    private fun clamped(filter: FilterMode): GpuSampler = RenderSystem.getDevice().createSampler(
        AddressMode.CLAMP_TO_EDGE,
        AddressMode.CLAMP_TO_EDGE,
        filter,
        filter,
        1,
        OptionalDouble.empty(),
    )
}
