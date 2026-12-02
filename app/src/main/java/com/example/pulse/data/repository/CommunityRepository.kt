package com.example.pulse.data.repository

import com.example.pulse.data.model.CommunityPost
import com.example.pulse.data.model.PostComment
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class CommunityRepository(
    private val firestore: FirebaseFirestore? = FirestoreProvider.db
) {

    fun getCommunityPostsFlow(): Flow<List<CommunityPost>> = callbackFlow {
        if (firestore == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = firestore.collection("community_posts")
            .orderBy("createdAt", Query.Direction.DESCENDING)

        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val posts = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(CommunityPost::class.java)?.copy(id = doc.id)
                }
                trySend(posts)
            } else {
                trySend(emptyList())
            }
        }
        awaitClose { listener.remove() }
    }

    fun getOnlineUsersCountFlow(): Flow<Int> = callbackFlow {
        if (firestore == null) {
            trySend(1)
            close()
            return@callbackFlow
        }
        val query = firestore.collection("users")
            .whereEqualTo("isOnline", true)

        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null || snapshot == null) {
                trySend(1)
                return@addSnapshotListener
            }
            val count = snapshot.documents.size.coerceAtLeast(1)
            trySend(count)
        }
        awaitClose { listener.remove() }
    }

    suspend fun getPostById(postId: String): CommunityPost? = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext null
        if (postId.isBlank()) return@withContext null
        try {
            val snapshot = db.collection("community_posts").document(postId).get().await()
            snapshot.toObject(CommunityPost::class.java)?.copy(id = snapshot.id)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun createCommunityPost(post: CommunityPost): Result<Unit> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(Exception("Firestore tidak tersedia"))
        try {
            val docRef = db.collection("community_posts").document()
            val postWithId = post.copy(id = docRef.id)
            docRef.set(postWithId).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updatePostContent(postId: String, newContent: String): Result<Unit> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(Exception("Firestore tidak tersedia"))
        if (postId.isBlank()) return@withContext Result.failure(Exception("PostID wajib diisi"))
        try {
            db.collection("community_posts").document(postId).update("content", newContent).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleLikePost(postId: String, uid: String, isLiked: Boolean, likerName: String = ""): Result<Unit> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(Exception("Firestore tidak tersedia"))
        if (postId.isBlank() || uid.isBlank()) return@withContext Result.failure(Exception("PostId dan UID tidak boleh kosong"))
        try {
            val postRef = db.collection("community_posts").document(postId)
            if (isLiked) {
                val updates = mutableMapOf<String, Any>(
                    "likedBy" to FieldValue.arrayUnion(uid),
                    "lastLikerId" to uid,
                    "lastInteractionAt" to System.currentTimeMillis()
                )
                if (likerName.isNotBlank()) {
                    updates["lastLikerName"] = likerName
                }
                postRef.update(updates).await()
            } else {
                postRef.update("likedBy", FieldValue.arrayRemove(uid)).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteCommunityPost(postId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(Exception("Firestore tidak tersedia"))
        if (postId.isBlank()) return@withContext Result.failure(Exception("PostID wajib diisi"))
        try {
            db.collection("community_posts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getCommentsFlow(postId: String): Flow<List<PostComment>> = callbackFlow {
        if (postId.isBlank() || firestore == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = firestore.collection("community_posts").document(postId)
            .collection("comments")
            .orderBy("createdAt", Query.Direction.ASCENDING)

        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val comments = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(PostComment::class.java)?.copy(id = doc.id)
                }
                trySend(comments)
            } else {
                trySend(emptyList())
            }
        }
        awaitClose { listener.remove() }
    }

    suspend fun addComment(postId: String, comment: PostComment): Result<Unit> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(Exception("Firestore tidak tersedia"))
        if (postId.isBlank()) return@withContext Result.failure(Exception("PostID wajib diisi"))
        try {
            val postRef = db.collection("community_posts").document(postId)
            val commentRef = postRef.collection("comments").document()
            val commentWithId = comment.copy(id = commentRef.id)

            db.runTransaction { transaction ->
                val postSnap = transaction.get(postRef)
                val currentCount = postSnap.getLong("commentsCount") ?: 0L
                transaction.set(commentRef, commentWithId)
                val updates = mapOf(
                    "commentsCount" to currentCount + 1,
                    "lastCommentAuthorId" to comment.authorId,
                    "lastCommentAuthorName" to comment.authorName,
                    "lastCommentText" to comment.text,
                    "lastInteractionAt" to System.currentTimeMillis()
                )
                transaction.update(postRef, updates)
            }.await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteComment(postId: String, commentId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(Exception("Firestore tidak tersedia"))
        if (postId.isBlank() || commentId.isBlank()) return@withContext Result.failure(Exception("PostID dan CommentID wajib diisi"))
        try {
            val postRef = db.collection("community_posts").document(postId)
            val commentRef = postRef.collection("comments").document(commentId)

            db.runTransaction { transaction ->
                val postSnap = transaction.get(postRef)
                val currentCount = postSnap.getLong("commentsCount") ?: 1L
                val newCount = (currentCount - 1).coerceAtLeast(0)
                transaction.delete(commentRef)
                transaction.update(postRef, "commentsCount", newCount)
            }.await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
