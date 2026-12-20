package com.amiami.gadgethub.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class NewsSourceType(val label: String) {
    LOCAL_SAMPLE("サンプル記事"),
    RSS_FEED("RSS取得");

    companion object {
        fun fromName(raw: String): NewsSourceType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LOCAL_SAMPLE
    }
}

@Entity(tableName = "news_articles")
data class NewsArticleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val summary: String,
    val category: String,
    val sourceName: String,
    val sourceUrl: String,
    val sourceType: String = NewsSourceType.LOCAL_SAMPLE.name,
    val publishedAt: String,
    val imageUrl: String = "",
) {
    val sourceTypeEnum: NewsSourceType
        get() = NewsSourceType.fromName(sourceType)
}

object NewsCategories {
    const val ALL = "すべて"
    val allFilters = listOf(ALL, "Android", "iOS", "Xiaomi", "カスタムROM", "新機種", "その他")
}
