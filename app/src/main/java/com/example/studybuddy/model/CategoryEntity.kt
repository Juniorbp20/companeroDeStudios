package com.example.studybuddy.model

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.studybuddy.R

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "icon")
    val icon: String = DEFAULT_ICON,

    @ColumnInfo(name = "color")
    val color: Int = DEFAULT_COLOR
) {
    val isDefault: Boolean
        get() = id in 1..4

    companion object {
        const val DEFAULT_ICON = "ic_cat_star"
        // Paleta de la app para las categorías por defecto (coincide con colors.xml).
        const val COLOR_GENERAL = 0xFF8B5CF6.toInt()
        const val COLOR_STUDY = 0xFF6366F1.toInt()
        const val COLOR_WORK = 0xFFF97316.toInt()
        const val COLOR_PERSONAL = 0xFF14B8A6.toInt()
        const val DEFAULT_COLOR = COLOR_GENERAL

        const val ID_GENERAL = 1
        const val ID_STUDY = 2
        const val ID_WORK = 3
        const val ID_PERSONAL = 4

        val DEFAULT_KEYS = listOf("general", "study", "work", "personal")

        val CUSTOM_COLORS = listOf(
            0xFF7C3AED.toInt(),
            0xFFF43F5E.toInt(),
            0xFFF59E0B.toInt(),
            0xFF10B981.toInt(),
            0xFF0EA5E9.toInt(),
            0xFFEC4899.toInt(),
            0xFF14B8A6.toInt(),
            0xFF6366F1.toInt()
        ),
            0xFFC62828.toInt(),
            0xFF3949AB.toInt(),
            0xFF6D4C41.toInt(),
            0xFF0097A7.toInt(),
            0xFFE91E63.toInt(),
            0xFF5E35B1.toInt(),
            0xFF1E88E5.toInt()
        )

        val ICON_KEYS = listOf(
            "ic_cat_star",
            "ic_cat_book",
            "ic_cat_briefcase",
            "ic_cat_home",
            "ic_cat_heart",
            "ic_cat_fitness",
            "ic_cat_cart",
            "ic_cat_music"
        )

        fun defaultCategories(): List<CategoryEntity> = listOf(
            CategoryEntity(id = ID_GENERAL, name = "general", icon = "ic_cat_star", color = COLOR_GENERAL),
            CategoryEntity(id = ID_STUDY, name = "study", icon = "ic_cat_book", color = COLOR_STUDY),
            CategoryEntity(id = ID_WORK, name = "work", icon = "ic_cat_briefcase", color = COLOR_WORK),
            CategoryEntity(id = ID_PERSONAL, name = "personal", icon = "ic_cat_home", color = COLOR_PERSONAL)
        )
    }
}

fun CategoryEntity.displayName(context: Context): String {
    val res = when (name) {
        "general" -> R.string.category_general
        "study" -> R.string.category_study
        "work" -> R.string.category_work
        "personal" -> R.string.category_personal
        else -> null
    }
    return res?.let { context.getString(it) } ?: name
}

fun String.categoryIconRes(): Int? {
    return if (this.isBlank()) null else
        try {
            com.example.studybuddy.R.drawable::class.java
                .getField(this)
                .getInt(null)
        } catch (e: Exception) {
            null
        }
}