package com.scampy_hippos.deals.data.repository

import javax.inject.Inject
import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore

data class StaffMember(
    val uid: String,
    val username: String,
    val available: Boolean,
    val openConversationCount: Long
)

// An account found by exact username. Deliberately carries no email or other personal data.
data class AccountLookup(
    val uid: String,
    val username: String,
    val role: UserRole
)

data class AuditLogEntry(
    val id: String,
    val adminId: String,
    val action: String,
    val targetUsername: String,
    val detail: String,
    val timestampMillis: Long?
)

/**
 * Admin-only operations. Admins manage support staff and can see aggregate numbers,
 * but never locations, chats, contacts, notes, or who opened which support conversation
 * (firestore.rules enforces this - nothing here can read those collections).
 *
 *  support_staff/{uid}       -> staff pool (admins can read, and switch someone to unavailable)
 *  admin_audit_log/{id}      -> append-only record of every admin action
 */
class AdminRepository @Inject constructor() {

    companion object {
        const val ACTION_PROMOTE = "PROMOTE_TO_SUPPORT"
        const val ACTION_DEMOTE = "DEMOTE_FROM_SUPPORT"
        const val ACTION_SET_UNAVAILABLE = "SET_STAFF_UNAVAILABLE"
        private const val AUDIT_LOG = "admin_audit_log"
    }

    private val firestore: FirebaseFirestore get() = Firebase.firestore("scampiehipposdeals")

    /** Everyone with the SUPPORT role, joined with their availability and workload. */
    fun loadStaff(onResult: (List<StaffMember>?, String?) -> Unit) {
        firestore.collection("users").whereEqualTo("role", UserRole.SUPPORT.name).get()
            .addOnSuccessListener { users ->
                firestore.collection("support_staff").get()
                    .addOnSuccessListener { pool ->
                        val poolById = pool.documents.associateBy { it.id }
                        val staff = users.documents.map { user ->
                            val poolDoc = poolById[user.id]
                            StaffMember(
                                uid = user.id,
                                username = user.getString("username") ?: "(no username)",
                                available = poolDoc?.getBoolean("available") ?: false,
                                openConversationCount = poolDoc?.getLong("openConversationCount") ?: 0L
                            )
                        }.sortedBy { it.username.lowercase() }
                        onResult(staff, null)
                    }
                    .addOnFailureListener { e -> onResult(null, e.localizedMessage) }
            }
            .addOnFailureListener { e -> onResult(null, e.localizedMessage) }
    }

    /** Finds one account by its exact username. No browsing or partial matches. */
    fun findAccountByUsername(username: String, onResult: (AccountLookup?, String?) -> Unit) {
        val normalized = username.trim().lowercase()
        if (normalized.isEmpty()) {
            onResult(null, "Enter a username.")
            return
        }

        firestore.collection("usernames").document(normalized).get()
            .addOnSuccessListener { usernameDoc ->
                val uid = usernameDoc.getString("uid")
                if (uid == null) {
                    onResult(null, "No account with the username '$normalized'.")
                    return@addOnSuccessListener
                }
                firestore.collection("users").document(uid).get()
                    .addOnSuccessListener { userDoc ->
                        val role = userDoc.getString("role")
                            ?.let { runCatching { UserRole.valueOf(it) }.getOrNull() }
                            ?: UserRole.USER
                        onResult(AccountLookup(uid, userDoc.getString("username") ?: normalized, role), null)
                    }
                    .addOnFailureListener { e -> onResult(null, e.localizedMessage) }
            }
            .addOnFailureListener { e -> onResult(null, e.localizedMessage) }
    }

    /** Makes the account support staff. They choose when to go available from the support chat screen. */
    fun promoteToSupport(adminUid: String, account: AccountLookup, onResult: (Boolean, String?) -> Unit) {
        val batch = firestore.batch()
        batch.update(firestore.collection("users").document(account.uid), "role", UserRole.SUPPORT.name)
        batch.set(
            auditEntry(),
            auditData(adminUid, ACTION_PROMOTE, account.uid, account.username, "Was ${account.role.name}")
        )
        batch.commit()
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
    }

    /**
     * Returns a staff member to a regular account and takes them out of the delegation pool.
     * Refused (here and by the rules) while conversations are still assigned to them.
     */
    fun demoteFromSupport(adminUid: String, member: StaffMember, onResult: (Boolean, String?) -> Unit) {
        if (member.openConversationCount > 0) {
            onResult(false, "${member.username} still has open conversations. They need to close them first.")
            return
        }

        val poolRef = firestore.collection("support_staff").document(member.uid)
        poolRef.get()
            .addOnSuccessListener { poolDoc ->
                val batch = firestore.batch()
                batch.update(firestore.collection("users").document(member.uid), "role", UserRole.USER.name)
                if (poolDoc.exists() && poolDoc.getBoolean("available") == true) {
                    batch.update(poolRef, "available", false)
                }
                batch.set(auditEntry(), auditData(adminUid, ACTION_DEMOTE, member.uid, member.username, ""))
                batch.commit()
                    .addOnSuccessListener { onResult(true, null) }
                    .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
            }
            .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
    }

    /** Stops new conversations being delegated to this staff member. Their existing ones stay with them. */
    fun setStaffUnavailable(adminUid: String, member: StaffMember, onResult: (Boolean, String?) -> Unit) {
        val batch = firestore.batch()
        batch.update(firestore.collection("support_staff").document(member.uid), "available", false)
        batch.set(auditEntry(), auditData(adminUid, ACTION_SET_UNAVAILABLE, member.uid, member.username, ""))
        batch.commit()
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
    }

    fun loadAuditLog(limit: Long = 50, onResult: (List<AuditLogEntry>?, String?) -> Unit) {
        firestore.collection(AUDIT_LOG)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(limit)
            .get()
            .addOnSuccessListener { snapshot ->
                onResult(snapshot.documents.map { doc ->
                    AuditLogEntry(
                        id = doc.id,
                        adminId = doc.getString("adminId") ?: "",
                        action = doc.getString("action") ?: "",
                        targetUsername = doc.getString("targetUsername") ?: "",
                        detail = doc.getString("detail") ?: "",
                        timestampMillis = doc.getTimestamp("timestamp")?.toDate()?.time
                    )
                }, null)
            }
            .addOnFailureListener { e -> onResult(null, e.localizedMessage) }
    }

    private fun auditEntry() = firestore.collection(AUDIT_LOG).document()

    private fun auditData(adminUid: String, action: String, targetUid: String, targetUsername: String, detail: String) =
        hashMapOf(
            "adminId" to adminUid,
            "action" to action,
            "targetUid" to targetUid,
            "targetUsername" to targetUsername,
            "detail" to detail,
            "timestamp" to FieldValue.serverTimestamp()
        )
}
