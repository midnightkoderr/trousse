package com.trousse.tools

data class ToolSections(val favorites: List<Tool>, val others: List<Tool>) {
    val isEmpty: Boolean get() = favorites.isEmpty() && others.isEmpty()
}

/**
 * Splits the tools that match into favorites and the rest. Every word of [query] has to appear somewhere in the
 * [searchText] of a tool. A [category] of null means all categories.
 */
fun filterTools(
    query: String,
    category: ToolCategory?,
    favorites: Set<Tool>,
    searchText: (Tool) -> String,
): ToolSections {
    val words = query.split(' ').filter { it.isNotBlank() }
    val (pinned, others) = Tool.entries
        .filter { category == null || it.category == category }
        .filter { tool ->
            val text = searchText(tool)
            words.all { text.contains(it, ignoreCase = true) }
        }
        .partition { it in favorites }
    return ToolSections(pinned, others)
}
