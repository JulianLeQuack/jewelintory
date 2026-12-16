package com.jewelintory.app.ui

import com.jewelintory.app.data.Item

/** Überschrift in der Liste: Name, sonst Art, sonst ein Platzhalter. */
internal fun Item.listTitle(): String = name.ifBlank { type }.ifBlank { "Artikel ohne Name" }

/** Art unter dem Namen; fehlt, wenn sie leer ist oder schon die Überschrift bildet. */
internal fun Item.listType(): String? = type.trim().takeIf { name.isNotBlank() && it.isNotEmpty() }
