package studio.sniffa.hideandseek.prop

enum class PropKind(
    val id: String,
    val scale: Float,
    private val idle: String?,
    private val deploy: String? = null,
    private val retract: String? = null,
    private val restless: String? = null,
    private val model: String? = null,
    val glows: Boolean = false,
    val trails: Boolean = false,
    val outline: Int = 0,
    val hidesWearer: Boolean = false,
) {

    RADAR("radar", 1.0f, "sweep", "deploy", "retract", glows = true),
    SNOWMAN("snowman", 1.0f, "watch", "deploy", "retract"),
    SNOWMAN_DISGUISE("snowman_disguise", 1.0f, "disguise", "deploy", "retract"),
    ANGEL("angel", 0.55f, "fly", "arrive", "leave", glows = true, trails = true),
    GIFT("gift", 1.0f, "wobble", "drop", "burst", restless = "shake"),
    TUNG("tung", 0.6f, "walk", "appear", "pop", outline = 0xFFF2C65A.toInt(), hidesWearer = true),
    ;

    val asset: String get() = model ?: id

    val texture: String get() = "textures/prop/$asset.png"

    val idleAnimation: String? get() = blockbenchName(idle)

    val deployAnimation: String? get() = blockbenchName(deploy)

    val retractAnimation: String? get() = blockbenchName(retract)

    val restlessAnimation: String? get() = blockbenchName(restless)

    private fun blockbenchName(name: String?): String? = name?.let { "animation.$id.$it" }

    companion object {
        const val RETRACT_SECONDS = 0.5

        const val RESTLESS_SECONDS = 1.8

        private val BY_ID = entries.associateBy { it.id }

        fun byId(id: String): PropKind? = BY_ID[id]
    }
}
