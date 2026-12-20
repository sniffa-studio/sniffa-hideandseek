package studio.sniffa.hideandseek.client.voucher

import net.minecraft.resources.Identifier
import studio.sniffa.hideandseek.HideAndSeek

enum class VoucherCard(val code: Int, val title: String, val model: Identifier, val glow: Int, val halo: Float, val sparkle: Float, val dust: Float, val orbiters: Int, val bright: Float) {
    FIVE(5, "5 €-Gutschein", HideAndSeek.id("props/gutschein_5"), 0x5AA8FF, 0.6f, 0.05f, 0.4f, 3, 0.8f),
    TEN(10, "10 €-Gutschein", HideAndSeek.id("props/gutschein_10"), 0x4F8DFF, 0.6f, 0.05f, 0.4f, 3, 0.8f),
    FIFTEEN(15, "15 €-Gutschein", HideAndSeek.id("props/gutschein_15"), 0xFF3B4E, 0.7f, 0.12f, 0.5f, 4, 1.1f),
    PLUS(100, "NoRiskClient+ · 1 Monat", HideAndSeek.id("props/gutschein_plus"), 0x3D7BFF, 0.7f, 0.12f, 0.5f, 4, 1.1f),
}
