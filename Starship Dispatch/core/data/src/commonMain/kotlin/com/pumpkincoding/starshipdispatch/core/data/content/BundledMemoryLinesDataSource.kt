package com.pumpkincoding.starshipdispatch.core.data.content

import com.pumpkincoding.starshipdispatch.core.domain.content.MemoryLines
import com.pumpkincoding.starshipdispatch.core.domain.content.MemoryLinesDataSource
import com.pumpkincoding.starshipdispatch.core.domain.content.MemoryLinesError
import com.pumpkincoding.starshipdispatch.core.domain.util.Result

/** The memory lines built into the app from content/memory-lines.json. Parsed once, on first use. */
class BundledMemoryLinesDataSource(
    private val json: String = BundledContent.MEMORY_LINES_JSON,
) : MemoryLinesDataSource {
    private val parsed: Result<MemoryLines, MemoryLinesError> by lazy { MemoryLines.parse(json) }

    override suspend fun memoryLines(): Result<MemoryLines, MemoryLinesError> = parsed
}
