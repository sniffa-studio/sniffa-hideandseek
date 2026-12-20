package studio.sniffa.hideandseek.client.prop.render

import com.geckolib.constant.DataTickets
import com.geckolib.constant.dataticket.DataTicket
import com.geckolib.renderer.GeoObjectRenderer
import com.geckolib.renderer.base.BoneSnapshots
import com.geckolib.renderer.base.GeoRenderState
import com.geckolib.renderer.base.GeoRenderer
import com.geckolib.renderer.base.RenderPassInfo
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.resources.Identifier
import studio.sniffa.hideandseek.client.prop.Prop
import studio.sniffa.hideandseek.client.seeker.radar.ScanPulse

class PropRenderer : GeoObjectRenderer<Prop, Prop, GeoRenderState.Impl>(PropModel()) {

    init {
        withRenderLayer(Glow(this))
    }

    override fun adjustRenderPose(pass: RenderPassInfo<GeoRenderState.Impl>) {
    }

    override fun addRenderData(animatable: Prop, relatedObject: Prop?, renderState: GeoRenderState.Impl, partialTick: Float) {
        renderState.addGeckolibData(DataTickets.TICK, animatable.age * TICKS_PER_SECOND)
        renderState.addGeckolibData(BLINK, ScanPulse.blink(animatable))
        renderState.addGeckolibData(OUTLINE_PASS, animatable.outlinePass)
        if (animatable.outlinePass) {
            renderState.addGeckolibData(DataTickets.RENDER_COLOR, animatable.kind.outline)
        }
    }

    override fun getRenderType(renderState: GeoRenderState.Impl, texture: Identifier): RenderType? =
        if (renderState.getOrDefaultGeckolibData(OUTLINE_PASS, false) == true) RenderTypes.outline(texture)
        else super.getRenderType(renderState, texture)

    override fun adjustModelBonesForRender(pass: RenderPassInfo<GeoRenderState.Impl>, snapshots: BoneSnapshots) {
        val blink = pass.renderState().getOrDefaultGeckolibData(BLINK, 0f) ?: 0f
        if (blink <= 0f) {
            return
        }
        val swell = 1f + NOSE_SWELL * blink
        snapshots.ifPresent(NOSE) { bone ->
            bone.setScale(bone.scaleX * swell, bone.scaleY * swell, bone.scaleZ * swell)
        }
    }

    private class Glow(renderer: GeoRenderer<Prop, Prop, GeoRenderState.Impl>) :
        AutoGlowingGeoLayer<Prop, Prop, GeoRenderState.Impl>(renderer) {

        override fun submitRenderTask(pass: RenderPassInfo<GeoRenderState.Impl>, collector: SubmitNodeCollector) {
            if (pass.renderState().getOrDefaultGeckolibData(OUTLINE_PASS, false) == true) return
            if (PropModel.kindOf(pass.renderState()).glows) super.submitRenderTask(pass, collector)
        }
    }

    private companion object {
        const val TICKS_PER_SECOND = 20.0
        const val NOSE_SWELL = 0.9f
        const val NOSE = "nose"
        val BLINK: DataTicket<Float> = DataTicket.create("sniffa_prop_blink", Float::class.javaObjectType)
        val OUTLINE_PASS: DataTicket<Boolean> = DataTicket.create("sniffa_prop_outline", Boolean::class.javaObjectType)
    }
}
