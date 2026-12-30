package com.example.core.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

const val CODE_VAULT_PAGE_ID = "page_code_vault"
const val PROMPT_VAULT_PAGE_ID = "page_prompt_vault"

@Entity(tableName = "home_pages")
data class HomePageEntity(
    @PrimaryKey val pageId: String, // UUID string or special vault page ID
    val pageOrder: Int, // 0 = main landing page with top clock widget slot
    val isDefaultLanding: Boolean = false,
    val label: String? = null
)

fun HomePageEntity.isSpecialVaultPage(): Boolean =
    pageId == CODE_VAULT_PAGE_ID || pageId == PROMPT_VAULT_PAGE_ID
