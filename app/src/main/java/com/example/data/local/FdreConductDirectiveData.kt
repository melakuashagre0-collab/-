package com.example.data.local

import androidx.compose.runtime.Immutable

@Immutable
data class FdreClause(
    val code: String,
    val text: String
)

@Immutable
data class FdreSubArticle(
    val id: String,
    val code: String,
    val title: String,
    val introText: String = "",
    val items: List<FdreClause> = emptyList(),
    val children: List<FdreSubArticle> = emptyList(),
    val footerNote: String = ""
)

@Immutable
data class FdreArticle(
    val id: String,
    val articleNumber: String,
    val title: String,
    val bodyText: String = "",
    val items: List<FdreClause> = emptyList(),
    val subArticles: List<FdreSubArticle> = emptyList(),
    val footerNote: String = ""
)

@Immutable
data class FdrePart(
    val id: String,
    val partLabel: String,
    val title: String,
    val accentColorHex: Long,
    val articles: List<FdreArticle>
)

object FdreConductDirectiveData {
    const val DOCUMENT_TITLE_AM = "በኢ.ፌ.ዲ.ሪ ትምህርት ሚኒስቴር የተማሪዎች የሥነ-ምግባር መመሪያ"
    const val DOCUMENT_TITLE_EN = "FDRE Ministry of Education Student Conduct Directive (2018 E.C.)"
    const val DOCUMENT_YEAR_AM = "2018 ዓ.ም • ትምህርት ሚኒስቴር"
    const val MINISTER_SIGNATURE = "አዲስ አበባ • 2018 ዓ.ም • ፕሮፌሰር ብርሀነ ነጋ (የኢ.ፌ.ዲ.ሪ ትምህርት ሚኒስቴር ሚኒስትር)"

    val parts: List<FdrePart> by lazy {
        listOf(
            fdreIntroPart,
            fdrePartOne,
            fdrePartTwo,
            fdrePartThree,
            fdrePartFour,
            fdrePartFive,
            fdrePartSix,
            fdrePartSeven
        )
    }

    val totalArticlesCount: Int by lazy {
        parts.sumOf { it.articles.size }
    }
}
