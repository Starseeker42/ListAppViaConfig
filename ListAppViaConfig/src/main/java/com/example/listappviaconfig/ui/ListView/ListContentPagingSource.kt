package com.example.listappviaconfig.ui.ListView

import android.os.SystemClock
import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.example.listappviaconfig.data.DataClasses.SqlContentPage
import com.example.listappviaconfig.data.DataClasses.SqlContentRow
import com.example.listappviaconfig.data.ListRepositoryInterface
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

class ListContentPagingSource(
    private val repositoryInterface: ListRepositoryInterface,
    private val fileName: String,
    private val sortColumn: String?,
    private val ascending: Boolean,
    private val filters: Map<String, String>,
    private val onPageLoaded: (SqlContentPage, Int, Long) -> Unit
) : PagingSource<Int, SqlContentRow>() {

    override suspend fun load(
        params: LoadParams<Int>
    ): LoadResult<Int, SqlContentRow> {
        val page = params.key ?: 1
        return try {
            val startedAt = SystemClock.elapsedRealtime()
            val result = repositoryInterface.getListContentPage(
                fileName = fileName,
                page = page,
                sortColumn = sortColumn,
                ascending = ascending,
                filters = filters
            )
            val duration = SystemClock.elapsedRealtime() - startedAt
            currentCoroutineContext().ensureActive()
            if (invalid) return LoadResult.Invalid()
            onPageLoaded(result, page, duration)

            LoadResult.Page(
                data = result.rows,
                prevKey = if (page > 1) page - 1 else null,
                nextKey = if (result.hasMore) page + 1 else null
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            return LoadResult.Error(error)
        }
    }

    override fun getRefreshKey(
        state: PagingState<Int, SqlContentRow>
    ): Int? {
        val anchor = state.anchorPosition ?: return null
        val closestPage = state.closestPageToPosition(anchor)
        return closestPage?.prevKey?.plus(1)
            ?: closestPage?.nextKey?.minus(1)
    }
}
