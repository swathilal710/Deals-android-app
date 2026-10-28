package com.scampy_hippos.deals.data.model

/**
 * A copy of one of the owner's documents/photos, shared with one Trusted User.
 * Record: shared_files/{fileId}_{recipientId}. The file itself is a private copy in
 * Firebase Storage at [storagePath] = shared/{ownerId}/{recipientId}/{shareId}/{name}.
 */
data class SharedFile(
    val id: String = "",
    val ownerId: String = "",
    val recipientId: String = "",
    val fileId: String = "",
    val name: String = "",
    val category: FileCategory = FileCategory.DOCUMENT,
    val documentType: DocumentType = DocumentType.OTHER,
    val formattedSize: String = "",
    val storagePath: String = "",
    val createdAtMillis: Long? = null
)
