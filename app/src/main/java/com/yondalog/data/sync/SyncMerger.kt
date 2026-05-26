package com.yondalog.data.sync

import com.yondalog.data.model.BackupJson
import com.yondalog.data.model.BookEntity
import com.yondalog.data.model.MemoBookCrossRef
import com.yondalog.data.model.MemoEntity
import com.yondalog.data.model.MemoTagEntity
import com.yondalog.data.model.SyncDeletedItem

class SyncMerger {
    data class MergeResult(
        val merged: BackupJson,
        val needsLocalUpdate: Boolean,
        val needsRemoteUpdate: Boolean
    )

    fun merge(local: BackupJson, remote: BackupJson): MergeResult {
        val localDeleted = buildDeletedMap(local.deletedItems)
        val remoteDeleted = buildDeletedMap(remote.deletedItems)

        val localBooks = local.books.associateBy { it.id }
        val remoteBooks = remote.books.associateBy { it.id }
        val localMemos = local.memos.associateBy { it.id }
        val remoteMemos = remote.memos.associateBy { it.id }
        val localTags = local.tags.associateBy { it.name }
        val remoteTags = remote.tags.associateBy { it.name }
        val localMemoBooks = local.memoBooks.associateBy { memoBookKey(it.memoId, it.bookId) }
        val remoteMemoBooks = remote.memoBooks.associateBy { memoBookKey(it.memoId, it.bookId) }

        val mergedDeleted = linkedMapOf<String, SyncDeletedItem>()

        val mergedBooks = mergeEntities(
            ids = collectIds(localBooks.keys, remoteBooks.keys, localDeleted, remoteDeleted, "book"),
            localItems = localBooks,
            remoteItems = remoteBooks,
            localDeleted = localDeleted,
            remoteDeleted = remoteDeleted,
            type = "book",
            updatedAt = { it.updatedAt },
            mergedDeleted = mergedDeleted
        )

        val mergedMemos = mergeEntities(
            ids = collectIds(localMemos.keys, remoteMemos.keys, localDeleted, remoteDeleted, "memo"),
            localItems = localMemos,
            remoteItems = remoteMemos,
            localDeleted = localDeleted,
            remoteDeleted = remoteDeleted,
            type = "memo",
            updatedAt = { it.updatedAt },
            mergedDeleted = mergedDeleted
        )

        val mergedMemoBooks = mergeMemoBooks(
            ids = collectMemoBookIds(localMemoBooks.keys, remoteMemoBooks.keys, localDeleted, remoteDeleted),
            localItems = localMemoBooks,
            remoteItems = remoteMemoBooks,
            localDeleted = localDeleted,
            remoteDeleted = remoteDeleted,
            mergedDeleted = mergedDeleted
        ).filter { memoBook ->
            mergedBooks.any { it.id == memoBook.bookId } && mergedMemos.any { it.id == memoBook.memoId }
        }

        val mergedTags = mergeTags(localTags, remoteTags)

        val mergedBackup = BackupJson(
            version = 3,
            exportedAt = maxOf(local.exportedAt, remote.exportedAt),
            books = mergedBooks.sortedBy { it.id },
            memos = mergedMemos.sortedBy { it.id },
            tags = mergedTags.sortedWith(compareBy<MemoTagEntity> { it.createdAt }.thenBy { it.name }),
            memoBooks = mergedMemoBooks.sortedBy { memoBookKey(it.memoId, it.bookId) },
            deletedItems = mergedDeleted.values.sortedWith(
                compareBy<SyncDeletedItem> { it.type }
                    .thenBy { it.primaryId }
                    .thenBy { it.secondaryId }
            )
        )

        val needsLocalUpdate = !isSameBackup(mergedBackup, local)
        val needsRemoteUpdate = !isSameBackup(mergedBackup, remote)

        return MergeResult(
            merged = mergedBackup,
            needsLocalUpdate = needsLocalUpdate,
            needsRemoteUpdate = needsRemoteUpdate
        )
    }

    private fun buildDeletedMap(items: List<SyncDeletedItem>): Map<String, SyncDeletedItem> {
        val map = mutableMapOf<String, SyncDeletedItem>()
        for (item in items) {
            val key = deletedKey(item.type, item.primaryId, item.secondaryId)
            val existing = map[key]
            if (existing == null || item.deletedAt > existing.deletedAt) {
                map[key] = item
            }
        }
        return map
    }

    private fun collectIds(
        localIds: Set<String>,
        remoteIds: Set<String>,
        localDeleted: Map<String, SyncDeletedItem>,
        remoteDeleted: Map<String, SyncDeletedItem>,
        type: String
    ): Set<String> {
        val ids = mutableSetOf<String>()
        ids.addAll(localIds)
        ids.addAll(remoteIds)
        ids.addAll(localDeleted.values.filter { it.type == type }.map { it.primaryId })
        ids.addAll(remoteDeleted.values.filter { it.type == type }.map { it.primaryId })
        return ids
    }

    private fun collectMemoBookIds(
        localIds: Set<String>,
        remoteIds: Set<String>,
        localDeleted: Map<String, SyncDeletedItem>,
        remoteDeleted: Map<String, SyncDeletedItem>
    ): Set<String> {
        val ids = mutableSetOf<String>()
        ids.addAll(localIds)
        ids.addAll(remoteIds)
        ids.addAll(localDeleted.values.filter { it.type == "memoBook" }.map { memoBookKey(it.primaryId, it.secondaryId) })
        ids.addAll(remoteDeleted.values.filter { it.type == "memoBook" }.map { memoBookKey(it.primaryId, it.secondaryId) })
        return ids
    }

    private fun <T> mergeEntities(
        ids: Set<String>,
        localItems: Map<String, T>,
        remoteItems: Map<String, T>,
        localDeleted: Map<String, SyncDeletedItem>,
        remoteDeleted: Map<String, SyncDeletedItem>,
        type: String,
        updatedAt: (T) -> Long,
        mergedDeleted: MutableMap<String, SyncDeletedItem>
    ): List<T> {
        val merged = mutableListOf<T>()
        for (id in ids) {
            val localItem = localItems[id]
            val remoteItem = remoteItems[id]
            val localDel = localDeleted[deletedKey(type, id, "")]
            val remoteDel = remoteDeleted[deletedKey(type, id, "")]

            val latestUpdate = maxOf(localItem?.let(updatedAt) ?: Long.MIN_VALUE, remoteItem?.let(updatedAt) ?: Long.MIN_VALUE)
            val latestDelete = maxOf(localDel?.deletedAt ?: Long.MIN_VALUE, remoteDel?.deletedAt ?: Long.MIN_VALUE)

            if (latestDelete > latestUpdate) {
                val winner = if ((localDel?.deletedAt ?: Long.MIN_VALUE) >= (remoteDel?.deletedAt ?: Long.MIN_VALUE)) {
                    localDel
                } else {
                    remoteDel
                }
                if (winner != null) {
                    mergedDeleted[deletedKey(type, id, "")] = winner
                }
                continue
            }

            val chosen = when {
                localItem == null -> remoteItem
                remoteItem == null -> localItem
                updatedAt(localItem) >= updatedAt(remoteItem) -> localItem
                else -> remoteItem
            }
            if (chosen != null) {
                merged.add(chosen)
            }
        }
        return merged
    }

    private fun mergeMemoBooks(
        ids: Set<String>,
        localItems: Map<String, MemoBookCrossRef>,
        remoteItems: Map<String, MemoBookCrossRef>,
        localDeleted: Map<String, SyncDeletedItem>,
        remoteDeleted: Map<String, SyncDeletedItem>,
        mergedDeleted: MutableMap<String, SyncDeletedItem>
    ): List<MemoBookCrossRef> {
        val merged = mutableListOf<MemoBookCrossRef>()
        for (key in ids) {
            val parts = key.split("|", limit = 2)
            if (parts.size != 2) continue
            val memoId = parts[0]
            val bookId = parts[1]
            val localItem = localItems[key]
            val remoteItem = remoteItems[key]
            val localDel = localDeleted[deletedKey("memoBook", memoId, bookId)]
            val remoteDel = remoteDeleted[deletedKey("memoBook", memoId, bookId)]

            val latestUpdate = maxOf(localItem?.createdAt ?: Long.MIN_VALUE, remoteItem?.createdAt ?: Long.MIN_VALUE)
            val latestDelete = maxOf(localDel?.deletedAt ?: Long.MIN_VALUE, remoteDel?.deletedAt ?: Long.MIN_VALUE)

            if (latestDelete > latestUpdate) {
                val winner = if ((localDel?.deletedAt ?: Long.MIN_VALUE) >= (remoteDel?.deletedAt ?: Long.MIN_VALUE)) {
                    localDel
                } else {
                    remoteDel
                }
                if (winner != null) {
                    mergedDeleted[deletedKey("memoBook", memoId, bookId)] = winner
                }
                continue
            }

            val chosen = when {
                localItem == null -> remoteItem
                remoteItem == null -> localItem
                localItem.createdAt >= remoteItem.createdAt -> localItem
                else -> remoteItem
            }
            if (chosen != null) {
                merged.add(chosen)
            }
        }
        return merged
    }

    private fun mergeTags(
        localItems: Map<String, MemoTagEntity>,
        remoteItems: Map<String, MemoTagEntity>
    ): List<MemoTagEntity> {
        return (localItems.keys + remoteItems.keys).mapNotNull { name ->
            val localItem = localItems[name]
            val remoteItem = remoteItems[name]
            when {
                localItem == null -> remoteItem
                remoteItem == null -> localItem
                localItem.updatedAt >= remoteItem.updatedAt -> localItem
                else -> remoteItem
            }
        }
    }

    private fun isSameBackup(a: BackupJson, b: BackupJson): Boolean {
        return sameBooks(a.books, b.books)
            && sameMemos(a.memos, b.memos)
            && sameTags(a.tags, b.tags)
            && sameMemoBooks(a.memoBooks, b.memoBooks)
            && sameDeletedItems(a.deletedItems, b.deletedItems)
    }

    private fun sameBooks(a: List<BookEntity>, b: List<BookEntity>): Boolean {
        val mapA = a.associateBy { it.id }
        val mapB = b.associateBy { it.id }
        return mapA == mapB
    }

    private fun sameMemos(a: List<MemoEntity>, b: List<MemoEntity>): Boolean {
        val mapA = a.associateBy { it.id }
        val mapB = b.associateBy { it.id }
        return mapA == mapB
    }

    private fun sameTags(a: List<MemoTagEntity>, b: List<MemoTagEntity>): Boolean {
        val mapA = a.associateBy { it.name }
        val mapB = b.associateBy { it.name }
        return mapA == mapB
    }

    private fun sameMemoBooks(a: List<MemoBookCrossRef>, b: List<MemoBookCrossRef>): Boolean {
        val mapA = a.associateBy { memoBookKey(it.memoId, it.bookId) }
        val mapB = b.associateBy { memoBookKey(it.memoId, it.bookId) }
        return mapA == mapB
    }

    private fun sameDeletedItems(a: List<SyncDeletedItem>, b: List<SyncDeletedItem>): Boolean {
        val mapA = a.associateBy { deletedKey(it.type, it.primaryId, it.secondaryId) }
        val mapB = b.associateBy { deletedKey(it.type, it.primaryId, it.secondaryId) }
        return mapA == mapB
    }

    private fun deletedKey(type: String, primaryId: String, secondaryId: String): String {
        return "$type|$primaryId|$secondaryId"
    }

    private fun memoBookKey(memoId: String, bookId: String): String {
        return "$memoId|$bookId"
    }
}
