package com.ujjwal.vek.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlin.random.Random

data class UserProfile(
    val uid: String = "",
    val name: String = "Ujjwal",
    val email: String = "",
    val friendCode: String = "",
    val totalStudyMinutes: Long = 0,
    val wakeUpStreak: Int = 0,
    val friends: List<String> = emptyList()
)

object UserCloudRepository {
    private val auth get() = FirebaseAuth.getInstance()
    private val db get() = FirebaseFirestore.getInstance()

    fun currentUid(): String? = auth.currentUser?.uid

    fun ensureUserProfile(onResult: (UserProfile?) -> Unit) {
        val user = auth.currentUser ?: return onResult(null)
        val docRef = db.collection("users").document(user.uid)

        docRef.get().addOnSuccessListener { snap ->
            if (snap.exists()) {
                val profile = UserProfile(
                    uid = user.uid,
                    name = snap.getString("name") ?: user.displayName ?: "Vek User",
                    email = snap.getString("email") ?: user.email ?: "",
                    friendCode = snap.getString("friendCode") ?: generateFriendCode(),
                    totalStudyMinutes = snap.getLong("totalStudyMinutes") ?: 0L,
                    wakeUpStreak = (snap.getLong("wakeUpStreak") ?: 0L).toInt(),
                    friends = (snap.get("friends") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                )
                onResult(profile)
            } else {
                val newCode = generateFriendCode()
                val newProfile = UserProfile(
                    uid = user.uid,
                    name = user.displayName ?: "Vek User",
                    email = user.email ?: "",
                    friendCode = newCode,
                    totalStudyMinutes = 0L,
                    wakeUpStreak = 1,
                    friends = emptyList()
                )
                val data = mapOf(
                    "uid" to newProfile.uid,
                    "name" to newProfile.name,
                    "email" to newProfile.email,
                    "friendCode" to newProfile.friendCode,
                    "totalStudyMinutes" to newProfile.totalStudyMinutes,
                    "wakeUpStreak" to newProfile.wakeUpStreak,
                    "friends" to newProfile.friends
                )
                docRef.set(data).addOnSuccessListener { onResult(newProfile) }
                    .addOnFailureListener { onResult(null) }
            }
        }.addOnFailureListener { onResult(null) }
    }

    fun updateStudyMinutes(totalMinutes: Long) {
        val uid = currentUid() ?: return
        db.collection("users").document(uid)
            .update("totalStudyMinutes", totalMinutes)
    }

    fun addFriendByCode(code: String, onComplete: (Boolean, String) -> Unit) {
        val myUid = currentUid() ?: return onComplete(false, "Pehle Google se login karo.")
        val cleanCode = code.trim().uppercase()
        if (cleanCode.isEmpty()) return onComplete(false, "Valid Friend Code daalo.")

        db.collection("users")
            .whereEqualTo("friendCode", cleanCode)
            .limit(1)
            .get()
            .addOnSuccessListener { query ->
                if (query.isEmpty) {
                    onComplete(false, "Ye Friend Code nahi mila.")
                    return@addOnSuccessListener
                }
                val friendDoc = query.documents.first()
                val friendUid = friendDoc.id
                if (friendUid == myUid) {
                    onComplete(false, "Apna hi code add nahi kar sakte!")
                    return@addOnSuccessListener
                }
                db.collection("users").document(myUid)
                    .update("friends", FieldValue.arrayUnion(friendUid))
                    .addOnSuccessListener {
                        onComplete(true, "${friendDoc.getString("name") ?: "Friend"} add ho gaya!")
                    }
                    .addOnFailureListener {
                        onComplete(false, "Friend add karne me error aaya.")
                    }
            }
            .addOnFailureListener { onComplete(false, "Network error, dobara try karo.") }
    }

    fun fetchLeaderboard(friendUids: List<String>, onResult: (List<UserProfile>) -> Unit) {
        val myUid = currentUid() ?: return onResult(emptyList())
        val allUids = (friendUids + myUid).distinct().take(10)
        if (allUids.isEmpty()) return onResult(emptyList())

        db.collection("users")
            .whereIn("uid", allUids)
            .get()
            .addOnSuccessListener { snap ->
                val list = snap.documents.map { d ->
                    UserProfile(
                        uid = d.getString("uid") ?: d.id,
                        name = d.getString("name") ?: "Vek User",
                        email = d.getString("email") ?: "",
                        friendCode = d.getString("friendCode") ?: "",
                        totalStudyMinutes = d.getLong("totalStudyMinutes") ?: 0L,
                        wakeUpStreak = (d.getLong("wakeUpStreak") ?: 0L).toInt()
                    )
                }.sortedByDescending { it.totalStudyMinutes }
                onResult(list)
            }
            .addOnFailureListener { onResult(emptyList()) }
    }

    private fun generateFriendCode(): String {
        val digits = Random.nextInt(1000, 9999)
        return "VEK-$digits"
    }
}
