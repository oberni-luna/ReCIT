package studio.lunabee.nouveaurecit.data.book

import java.net.URLEncoder

/**
 * `Model/Books/Bookshop.swift`: a site where a work can be found outside the reader's network, searched
 * by its title and its author — never by an ISBN: a list holds a work, and the site then shows every
 * edition it stocks.
 */
enum class Bookshop(private val searchPage: String, private val queryName: String) {
    /** Second-hand books. */
    Recyclivre(searchPage = "https://www.recyclivre.com/search", queryName = "q"),

    /** Independent bookshops, which reserve a copy near the reader. */
    ChezMonLibraire(searchPage = "https://www.chez-mon-libraire.fr/listeliv.php", queryName = "mots_recherche"),
    ;

    /** The site's search for a work: its [title], then its first author's name when it has one. */
    fun searchUrl(title: String, authorName: String?): String {
        val query: String = listOfNotNull(title, authorName).map(String::trim).filter(String::isNotEmpty).joinToString(" ")
        // The encoder writes a space as `+` and a `+` as `%2B`: only the spaces are left to rewrite.
        return "$searchPage?$queryName=${URLEncoder.encode(query, "UTF-8").replace("+", "%20")}"
    }
}
