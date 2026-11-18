package com.ownly.app.data.repo

import android.net.Uri
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.ownly.app.data.model.Attachment
import com.ownly.app.data.model.Product
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * A file picked on-device that still needs to be uploaded with a product.
 * [kind] is one of Product.KIND_*.
 */
data class LocalFile(
    val uri: Uri,
    val name: String,
    val kind: String,
    val mime: String,
)

class ProductRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val storage: FirebaseStorage = FirebaseStorage.getInstance(),
) {
    private fun uid(): String =
        auth.currentUser?.uid ?: error("Not signed in")

    private fun productsCollection() =
        db.collection("users").document(uid()).collection("products")

    /** Live list of the user's products; emits null until the first snapshot arrives. */
    fun observeProducts(): Flow<List<Product>?> = callbackFlow {
        val registration = productsCollection()
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val products = snapshot?.documents?.mapNotNull { doc ->
                    Product.fromSnapshot(doc.id, doc.data ?: emptyMap())
                } ?: emptyList()
                trySend(products)
            }
        awaitClose { registration.remove() }
    }

    suspend fun getProduct(productId: String): Product? {
        val doc = productsCollection().document(productId).get().await()
        return doc.data?.let { Product.fromSnapshot(doc.id, it) }
    }

    /**
     * Uploads [localFiles] to Storage, appends them as attachments and saves the product.
     * Returns the new product id.
     */
    suspend fun addProduct(product: Product, localFiles: List<LocalFile>): String {
        val attachments = uploadFiles(localFiles) + product.attachments
        val withPhoto = product.copy(
            attachments = attachments,
            photoUrl = attachments.firstOrNull { it.kind == Product.KIND_PHOTO }?.url,
        )
        val id = productsCollection().document().id
        productsCollection().document(id).set(withPhoto.copy(id = id).toMap()).await()
        return id
    }

    /** Same as [addProduct] for an existing product; deletes files of [removedAttachments]. */
    suspend fun updateProduct(
        product: Product,
        localFiles: List<LocalFile>,
        removedAttachments: List<Attachment>,
    ) {
        removedAttachments.forEach { deleteFileQuietly(it.url) }
        val newOnes = uploadFiles(localFiles)
        val attachments = product.attachments.filter { kept ->
            removedAttachments.none { it.id == kept.id }
        } + newOnes
        val withPhoto = product.copy(
            attachments = attachments,
            photoUrl = attachments.firstOrNull { it.kind == Product.KIND_PHOTO }?.url,
        )
        productsCollection().document(product.id).set(withPhoto.toMap()).await()
    }

    /**
     * Deletes the product document, every attached file, and the cases opened
     * for it. Returns the ids of the cases it removed so callers can cancel
     * their follow-up reminders.
     */
    suspend fun deleteProduct(product: Product): List<String> {
        product.attachments.forEach { deleteFileQuietly(it.url) }

        val deletedCaseIds = mutableListOf<String>()
        try {
            val cases = db.collection("users").document(uid())
                .collection("cases")
                .whereEqualTo("productId", product.id)
                .get()
                .await()
            cases.documents.forEach { doc ->
                doc.reference.delete().await()
                deletedCaseIds += doc.id
            }
        } catch (_: Exception) {
            // Never block deleting the product because case cleanup failed.
        }

        productsCollection().document(product.id).delete().await()
        return deletedCaseIds
    }

    // ---- Storage helpers ----

    private suspend fun uploadFiles(files: List<LocalFile>): List<Attachment> =
        files.map { file ->
            val ref = storage.reference.child("users/${uid()}/files/${UUID.randomUUID()}")
            ref.putFile(file.uri).await()
            Attachment(
                id = UUID.randomUUID().toString(),
                name = file.name,
                url = ref.downloadUrl.await().toString(),
                kind = file.kind,
                mime = file.mime,
            )
        }

    private suspend fun deleteFileQuietly(url: String) {
        if (url.isBlank()) return
        try {
            storage.getReferenceFromUrl(url).delete().await()
        } catch (_: Exception) {
            // Storage cleanup is best-effort; never block a save/delete on it.
        }
    }
}
