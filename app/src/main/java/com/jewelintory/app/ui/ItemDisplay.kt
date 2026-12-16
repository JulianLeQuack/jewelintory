package com.jewelintory.app.ui

import com.jewelintory.app.data.Item
import com.jewelintory.app.util.formatLength
import com.jewelintory.app.util.formatWeight

/** Überschrift in der Liste: Name, sonst Art, sonst ein Platzhalter. */
internal fun Item.listTitle(): String = name.ifBlank { type }.ifBlank { "Artikel ohne Name" }

/** Gefüllte Felder unter dem Namen. Leere Felder fehlen; die Art steht nur, wenn sie nicht schon die Überschrift ist. */
internal fun Item.listDetails(): String = listOfNotNull(
    type.takeIf { name.isNotBlank() && it.isNotBlank() },
    alloy.ifBlank { null },
    karat?.let { "$it Karat" },
    weightGrams?.let { formatWeight(it, weightUnit) },
    chainLengthCm?.let { "Kette ${formatLength(it)}" },
    stones.ifBlank { null }
).joinToString(" · ")
