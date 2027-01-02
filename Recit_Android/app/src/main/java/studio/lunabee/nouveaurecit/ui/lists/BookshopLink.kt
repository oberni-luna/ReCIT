package studio.lunabee.nouveaurecit.ui.lists

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.book.Bookshop

// `Bookshop+Link.swift`: what a bookshop's row under « Où trouver ce livre ? » shows.

@get:StringRes
internal val Bookshop.linkTitle: Int
    get() = when (this) {
        Bookshop.Recyclivre -> R.string.list_where_to_find_recyclivre_title
        Bookshop.ChezMonLibraire -> R.string.list_where_to_find_chez_mon_libraire_title
    }

@get:StringRes
internal val Bookshop.linkSubtitle: Int
    get() = when (this) {
        Bookshop.Recyclivre -> R.string.list_where_to_find_recyclivre_subtitle
        Bookshop.ChezMonLibraire -> R.string.list_where_to_find_chez_mon_libraire_subtitle
    }

@get:DrawableRes
internal val Bookshop.logo: Int
    get() = when (this) {
        Bookshop.Recyclivre -> R.drawable.bookshop_recyclivre
        Bookshop.ChezMonLibraire -> R.drawable.bookshop_chez_mon_libraire
    }
