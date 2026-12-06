package com.circulo.ui.util

/** Letras del índice lateral de contactos: alfabeto español y `#` para el resto. */
val IndexLetters: List<String> =
    ('A'..'N').map { it.toString() } + "Ñ" + ('O'..'Z').map { it.toString() } + "#"

private val Accents = mapOf(
    'Á' to 'A', 'À' to 'A', 'Ä' to 'A', 'Â' to 'A',
    'É' to 'E', 'È' to 'E', 'Ë' to 'E', 'Ê' to 'E',
    'Í' to 'I', 'Ì' to 'I', 'Ï' to 'I', 'Î' to 'I',
    'Ó' to 'O', 'Ò' to 'O', 'Ö' to 'O', 'Ô' to 'O',
    'Ú' to 'U', 'Ù' to 'U', 'Ü' to 'U', 'Û' to 'U',
    'Ç' to 'C',
)

/** Letra del índice para un nombre: sin tildes (Á → A), respetando la Ñ; si no es una letra, `#`. */
fun indexLetterOf(name: String): String {
    val first = name.trim().firstOrNull()?.uppercaseChar() ?: return "#"
    if (first == 'Ñ') return "Ñ"
    val base = Accents[first] ?: first
    return if (base in 'A'..'Z') base.toString() else "#"
}

/** Clave para ordenar nombres en español: sin tildes y con la Ñ entre la N y la O. */
fun sortKeyOf(name: String): String = name.trim().lowercase().map { char ->
    when (val upper = char.uppercaseChar()) {
        'Ñ' -> "n~"
        else -> (Accents[upper] ?: upper).lowercaseChar().toString()
    }
}.joinToString("")

/** Iniciales para el monograma de una persona o un círculo. */
fun initialsOf(name: String): String = name.split(' ')
    .filter { it.isNotBlank() }
    .take(2)
    .joinToString("") { it.first().uppercase() }
    .ifEmpty { "·" }

/** Codifica un texto para usarlo dentro de una URL. */
fun urlEncode(text: String): String = buildString {
    text.encodeToByteArray().forEach { byte ->
        val char = byte.toInt().toChar()
        if (byte >= 0 && (char.isLetterOrDigit() || char in "-_.~")) {
            append(char)
        } else {
            append('%')
            append((byte.toInt() and 0xFF).toString(16).uppercase().padStart(2, '0'))
        }
    }
}

fun phoneUri(phone: String): String = "tel:" + phone.filter { it.isDigit() || it == '+' }

fun mapsUri(address: String): String = "https://www.google.com/maps/search/?api=1&query=" + urlEncode(address)

/** "1 persona", "3 personas". */
fun peopleCount(count: Int): String = if (count == 1) "1 persona" else "$count personas"
