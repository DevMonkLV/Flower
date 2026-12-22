package com.example.kbt_kval_darbs.data.transfer

import android.content.ContentResolver
import android.net.Uri
import com.example.kbt_kval_darbs.data.repository.CbtRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DiaryDocuments(
    private val resolver: ContentResolver,
    private val repository: CbtRepository
) {
    suspend fun export(uri: Uri) = withContext(Dispatchers.IO) {
        val csv = DiaryCsv.encode(repository.snapshot())
        val stream = checkNotNull(resolver.openOutputStream(uri, "wt"))
        stream.bufferedWriter(Charsets.UTF_8).use { it.write(csv) }
    }

    suspend fun previewImport(uri: Uri) = withContext(Dispatchers.IO) {
        val stream = checkNotNull(resolver.openInputStream(uri))
        stream.bufferedReader(Charsets.UTF_8).use(DiaryCsv::read)
    }
}
