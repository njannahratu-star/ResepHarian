package com.resepharian.app.data.translation

import com.resepharian.app.domain.QueryTranslator
import javax.inject.Inject

/**
 * Implementasi sementara [QueryTranslator] sebelum T-051 yang mengembalikan kueri apa adanya.
 */
class IdentityQueryTranslator @Inject constructor() : QueryTranslator {
    override suspend fun translateToEnglish(query: String): String = query
}
