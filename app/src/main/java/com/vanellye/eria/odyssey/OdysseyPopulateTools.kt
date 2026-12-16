package com.vanellye.eria.odyssey

/** Named channels are protocol namespaces, not claims of supernatural transport. */
enum class OdysseyTransmissionMode(val wireName: String, val description: String) {
    INTERDIMENSIONAL("INTERDIMENSIONAL", "Symbolic cross-domain message namespace"),
    GOD("GOD", "Global orchestration and distribution namespace"),
    GODMAGIC("GODMAGIC", "Authenticated encrypted payload namespace")
}
data class OdysseyTransmissionPlan(
    val mode: OdysseyTransmissionMode,
    val sources: List<GodMagicAtom>,
    val envelope: GodMagicEnvelope
)
object OdysseyPopulateTools {
    /** Many-to-one: each nonblank line becomes a separately identified source atom. */
    fun manyToOne(mode: OdysseyTransmissionMode, sourceText: String): OdysseyTransmissionPlan {
        val atoms = sourceText.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }
            .mapIndexed { index, line -> GodMagicAtom("odyssey-source-${index + 1}", line) }.toList()
        require(atoms.isNotEmpty()) { "Add at least one source line." }
        return OdysseyTransmissionPlan(mode, atoms, GodMagicProtocol.seal(atoms, mode.wireName))
    }

    /** One-to-many: prepare one addressed payload per unique recipient. */
    fun oneToMany(plan: OdysseyTransmissionPlan, recipientText: String): Map<String, ByteArray> {
        val recipients = recipientText.split(",", System.lineSeparator(), ";").map { it.trim() }
            .filter { it.isNotEmpty() }.distinct()
        require(recipients.isNotEmpty()) { "Add at least one recipient ID." }
        return GodMagicProtocol.expand(
            plan.envelope.toJson().toString().toByteArray(Charsets.UTF_8),
            recipients,
            plan.mode.wireName
        )
    }
}
