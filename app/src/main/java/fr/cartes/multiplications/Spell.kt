package fr.cartes.multiplications

import org.json.JSONArray

/**
 * Épeler un mot à voix haute : « bé, o, u, cé, ache, e » → « bouche ».
 * Tous les mots de la grammaire ont été vérifiés dans le vocabulaire du modèle Vosk français
 * (« cédille » et « tréma » n'y sont pas : pour ç, ï, ë, on utilise le clavier).
 */
object Spell {
    sealed class Act {
        data class Add(val s: String) : Act()
        object Erase : Act()
        object Done : Act()
    }

    private val LETTERS: Map<String, Char> = buildMap {
        ('a'..'z').forEach { put(it.toString(), it) }
        put("bé", 'b'); put("cé", 'c'); put("dé", 'd'); put("eu", 'e'); put("euh", 'e')
        put("effe", 'f'); put("gé", 'g'); put("hache", 'h'); put("ji", 'j'); put("ka", 'k')
        put("elle", 'l'); put("aile", 'l'); put("aime", 'm'); put("haine", 'n'); put("pé", 'p')
        put("qu", 'q'); put("ku", 'q'); put("erre", 'r'); put("air", 'r'); put("esse", 's')
        put("té", 't'); put("vé", 'v'); put("ixe", 'x'); put("zed", 'z')
    }

    val GRAMMAR: String by lazy {
        val arr = JSONArray()
        (LETTERS.keys + listOf(
            "i grec", "double vé", "accent aigu", "accent grave", "accent circonflexe",
            "deux", "apostrophe", "tiret", "espace", "efface", "effacer", "j'ai fini", "fini", "valider"
        )).forEach { arr.put(it) }
        arr.put("[unk]")
        arr.toString()
    }

    private fun accent(c: Char, kind: String): Char = when (kind) {
        "aigu" -> if (c == 'e') 'é' else c
        "grave" -> when (c) { 'e' -> 'è'; 'a' -> 'à'; 'u' -> 'ù'; else -> c }
        "circonflexe" -> when (c) { 'a' -> 'â'; 'e' -> 'ê'; 'i' -> 'î'; 'o' -> 'ô'; 'u' -> 'û'; else -> c }
        else -> c
    }

    fun parse(text: String): List<Act> {
        val t = text.lowercase().split(' ').filter { it.isNotBlank() && it != "[unk]" }
        val out = mutableListOf<Act>()
        var i = 0
        fun letterAt(k: Int): Char? {
            val w = t.getOrNull(k) ?: return null
            return LETTERS[w]
        }
        while (i < t.size) {
            val w = t[i]
            when {
                w == "double" && t.getOrNull(i + 1) in setOf("vé", "v") -> { out += Act.Add("w"); i += 2; continue }
                w == "deux" -> {
                    val l = letterAt(i + 1)
                    if (l != null) { out += Act.Add("$l$l"); i += 2; continue }
                }
                w == "i" && t.getOrNull(i + 1) == "grec" -> { out += Act.Add("y"); i += 2; continue }
                w == "apostrophe" -> out += Act.Add("'")
                w == "tiret" -> out += Act.Add("-")
                w == "espace" -> out += Act.Add(" ")
                w == "efface" || w == "effacer" -> out += Act.Erase
                w == "fini" || w == "valider" -> out += Act.Done
                LETTERS.containsKey(w) -> {
                    var c = LETTERS.getValue(w)
                    if (t.getOrNull(i + 1) == "accent" && t.getOrNull(i + 2) != null) {
                        c = accent(c, t[i + 2]); i += 2
                    }
                    out += Act.Add(c.toString())
                }
            }
            i++
        }
        return out
    }
}
