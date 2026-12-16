/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.data

/**
 * Classic Catholic books from Project Gutenberg (public domain in the USA and most countries),
 * downloaded as EPUB on request and added to Books.
 */
object Gutenberg {
    data class Title(val id: Int, val title: String, val author: String)

    val CLASSICS = listOf(
        Title(1653, "The Imitation of Christ (Benham translation)", "Thomas à Kempis"),
        Title(3296, "The Confessions", "St Augustine"),
        Title(16772, "The Story of a Soul", "St Thérèse of Lisieux"),
        Title(8120, "The Life of St Teresa of Jesus", "St Teresa of Ávila"),
        Title(24534, "The Autobiography of St Ignatius", "St Ignatius of Loyola"),
        Title(72411, "The Glories of Mary", "St Alphonsus Liguori"),
        Title(21152, "On Loving God", "St Bernard of Clairvaux"),
        Title(5657, "The Practice of the Presence of God", "Brother Lawrence"),
        Title(36402, "On Union with God", "St Albert the Great"),
        Title(38355, "Light and Peace", "Fr Quadrupani"),
        Title(73661, "Maxims and Counsels for Every Day of the Year", "St Francis de Sales"),
        Title(9184, "The Spirit of St Francis de Sales", "Jean-Pierre Camus"),
        Title(48887, "The Month of Mary", "St Francis de Sales"),
        Title(7403, "Letters", "St Catherine of Siena"),
        Title(4544, "The Cell of Self-Knowledge", "Early English mystics"),
        Title(45304, "The City of God, Volume I", "St Augustine"),
        Title(45305, "The City of God, Volume II", "St Augustine"),
        Title(17611, "Summa Theologica, Part I", "St Thomas Aquinas"),
        Title(20450, "Lives of the Saints: January–March", "Alban Butler"),
    )

    fun download(library: Library, t: Title, progress: (Long, Long) -> Unit): Library.Item {
        val bytes = Downloads.fetch("https://www.gutenberg.org/ebooks/${t.id}.epub.noimages", progress = progress)
        val item = library.importBytes("pg${t.id}.epub", bytes, t.title)
        library.setShelf(item.id, "book")
        library.setSource(item.id, "gutenberg:${t.id}")
        return item.copy(shelf = "book", source = "gutenberg:${t.id}")
    }
}
