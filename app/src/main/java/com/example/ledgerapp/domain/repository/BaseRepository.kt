package com.example.ledgerapp.domain.repository

import com.example.ledgerapp.domain.util.Resource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

abstract class BaseRepository {
    protected fun <T> networkBoundResource(
        query: () -> Flow<T>,
        fetch: suspend () -> T,
        saveFetchResult: suspend (T) -> Unit,
        shouldFetch: (T) -> Boolean = { true }
    ): Flow<Resource<T>> = flow {
        // Simple implementation for now
        emit(Resource.Loading())
        val data = query()
        // ... implementation details can be added later as needed
    }
}
