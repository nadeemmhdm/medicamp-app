package com.medicamp.app.data.repository

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.medicamp.app.data.model.StaffRole
import com.medicamp.app.data.model.StaffUser
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

sealed interface AuthResult {
    data class Success(val staff: StaffUser) : AuthResult
    data object Unauthorized : AuthResult
    data object Disabled : AuthResult
    data class Error(val message: String) : AuthResult
}

@Singleton
class AuthRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val auth: FirebaseAuth?,
    private val database: FirebaseDatabase?
) {

    fun observeAuthStaff(): Flow<StaffUser?> = callbackFlow {
        if (auth == null || database == null) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }

        var staffListener: ValueEventListener? = null
        var totpListener: ValueEventListener? = null
        var staffUid: String? = null
        var latestBaseStaff: StaffUser? = null
        var latestTotp: Pair<Boolean, String?> = false to null

        fun emitCombined() {
            val base = latestBaseStaff ?: return
            val enabled = latestTotp.first || base.totpEnabled
            val secret = latestTotp.second ?: base.totpSecret
            trySend(base.copy(totpEnabled = enabled, totpSecret = secret))
        }

        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            staffListener?.let { listener ->
                staffUid?.let { uid ->
                    database.getReference("staff").child(uid).removeEventListener(listener)
                }
            }
            totpListener?.let { listener ->
                staffUid?.let { uid ->
                    database.getReference("staffTotp").child(uid).removeEventListener(listener)
                }
            }
            staffListener = null
            totpListener = null
            staffUid = null
            latestBaseStaff = null
            latestTotp = false to null

            if (user == null) {
                trySend(null)
                return@AuthStateListener
            }

            staffUid = user.uid
            val totpRef = database.getReference("staffTotp").child(user.uid)
            val tListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val enabled = snapshot.child("totpEnabled").getValue(Boolean::class.java) ?: false
                    val secret = snapshot.child("totpSecret").getValue(String::class.java)
                    latestTotp = enabled to secret
                    emitCombined()
                }
                override fun onCancelled(error: DatabaseError) {}
            }
            totpListener = tListener
            totpRef.addValueEventListener(tListener)

            val ref = database.getReference("staff").child(user.uid)
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        val parsed = parseStaffSnapshot(user.uid, user.email.orEmpty(), snapshot)
                        if (parsed != null && parsed.active) {
                            latestBaseStaff = parsed
                            emitCombined()
                        } else {
                            auth.signOut()
                            trySend(null)
                        }
                    } else {
                        // Backward-compatible check against existing website `/admins/{uid}`
                        database.getReference("admins").child(user.uid).get()
                            .addOnSuccessListener { adminSnap ->
                                if (adminSnap.exists() && adminSnap.getValue(Boolean::class.java) == true) {
                                    latestBaseStaff = StaffUser(
                                        uid = user.uid,
                                        email = user.email.orEmpty(),
                                        name = user.displayName ?: "Admin",
                                        role = StaffRole.ADMIN,
                                        active = true
                                    )
                                    emitCombined()
                                } else {
                                    auth.signOut()
                                    trySend(null)
                                }
                            }
                            .addOnFailureListener {
                                trySend(null)
                            }
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    trySend(null)
                }
            }
            staffListener = listener
            ref.addValueEventListener(listener)
        }

        auth.addAuthStateListener(authListener)
        awaitClose {
            auth.removeAuthStateListener(authListener)
            staffListener?.let { listener ->
                staffUid?.let { uid ->
                    database.getReference("staff").child(uid).removeEventListener(listener)
                }
            }
            totpListener?.let { listener ->
                staffUid?.let { uid ->
                    database.getReference("staffTotp").child(uid).removeEventListener(listener)
                }
            }
        }
    }

    suspend fun signIn(email: String, password: String): AuthResult {
        if (auth == null || database == null) {
            return AuthResult.Error("Firebase is not configured. Add app/google-services.json.")
        }
        return try {
            val res = auth.signInWithEmailAndPassword(email.trim(), password).await()
            val user = res.user ?: return AuthResult.Unauthorized
            val totpSnap = database.getReference("staffTotp").child(user.uid).get().await()
            val totpEnabled = totpSnap.child("totpEnabled").getValue(Boolean::class.java) ?: false
            val totpSecret = totpSnap.child("totpSecret").getValue(String::class.java)

            val staffSnap = database.getReference("staff").child(user.uid).get().await()
            if (staffSnap.exists()) {
                val staff = parseStaffSnapshot(user.uid, user.email.orEmpty(), staffSnap)
                when {
                    staff == null -> {
                        auth.signOut()
                        AuthResult.Unauthorized
                    }
                    !staff.active -> {
                        auth.signOut()
                        AuthResult.Disabled
                    }
                    else -> AuthResult.Success(
                        staff.copy(
                            totpEnabled = totpEnabled || staff.totpEnabled,
                            totpSecret = totpSecret ?: staff.totpSecret
                        )
                    )
                }
            } else {
                val adminSnap = database.getReference("admins").child(user.uid).get().await()
                if (adminSnap.exists() && adminSnap.getValue(Boolean::class.java) == true) {
                    AuthResult.Success(
                        StaffUser(
                            uid = user.uid,
                            email = user.email.orEmpty(),
                            name = user.displayName ?: "Admin",
                            role = StaffRole.ADMIN,
                            active = true,
                            totpEnabled = totpEnabled,
                            totpSecret = totpSecret
                        )
                    )
                } else {
                    auth.signOut()
                    AuthResult.Unauthorized
                }
            }
        } catch (e: Exception) {
            AuthResult.Error(e.localizedMessage ?: "Authentication failed")
        }
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> {
        val firebaseAuth = auth ?: return Result.failure(IllegalStateException("Firebase not configured"))
        return runCatching {
            firebaseAuth.sendPasswordResetEmail(email.trim()).await()
            Unit
        }
    }

    fun signOut() {
        auth?.signOut()
    }

    /**
     * Admin-only: Provisions a new staff account using a secondary FirebaseApp so the
     * current Admin session is never interrupted.
     */
    suspend fun createStaffAccount(
        name: String,
        email: String,
        password: String,
        role: StaffRole,
        adminUid: String
    ): Result<StaffUser> {
        if (auth == null) {
            return Result.failure(IllegalStateException("Firebase not configured"))
        }
        val db = database ?: return Result.failure(IllegalStateException("Firebase not configured"))
        return runCatching {
            val primaryApp = FirebaseApp.getInstance()
            val secondaryName = "MedicampStaffProvisioner"
            val secondaryApp = FirebaseApp.getApps(context).firstOrNull { it.name == secondaryName }
                ?: FirebaseApp.initializeApp(context, primaryApp.options, secondaryName)

            val secondaryAuth = FirebaseAuth.getInstance(secondaryApp)
            val created = secondaryAuth.createUserWithEmailAndPassword(email.trim(), password).await()
            val newUid = created.user?.uid ?: error("Failed to allocate user UID")
            secondaryAuth.signOut()

            val now = System.currentTimeMillis()
            val staffMap = mapOf(
                "uid" to newUid,
                "email" to email.trim(),
                "name" to name.trim(),
                "role" to role.wireValue,
                "active" to true,
                "canCorrectAttendance" to (role == StaffRole.ADMIN),
                "createdAt" to now,
                "createdBy" to adminUid
            )
            val updates = mutableMapOf<String, Any?>(
                "staff/$newUid" to staffMap
            )
            if (role == StaffRole.ADMIN) {
                updates["admins/$newUid"] = true
            }
            db.reference.updateChildren(updates).await()

            StaffUser(
                uid = newUid,
                email = email.trim(),
                name = name.trim(),
                role = role,
                active = true,
                canCorrectAttendance = (role == StaffRole.ADMIN),
                createdAt = now,
                createdBy = adminUid
            )
        }
    }

    suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> = runCatching {
        val firebaseAuth = auth ?: error("Firebase not configured")
        val user = firebaseAuth.currentUser ?: error("Not signed in")
        val email = user.email ?: error("Account email unavailable")
        val credential = EmailAuthProvider.getCredential(email, currentPassword)
        user.reauthenticate(credential).await()
        user.updatePassword(newPassword).await()
    }

    suspend fun deleteAccount(currentPassword: String): Result<Unit> = runCatching {
        val firebaseAuth = auth ?: error("Firebase not configured")
        val db = database ?: error("Firebase not configured")
        val user = firebaseAuth.currentUser ?: error("Not signed in")
        val email = user.email ?: error("Account email unavailable")
        val uid = user.uid
        val credential = EmailAuthProvider.getCredential(email, currentPassword)
        user.reauthenticate(credential).await()
        db.reference.updateChildren(
            mapOf(
                "staff/$uid" to null,
                "admins/$uid" to null
            )
        ).await()
        user.delete().await()
    }

    suspend fun enableTotp(uid: String, secret: String): Result<Unit> = runCatching {
        val db = database ?: error("Firebase not configured")
        db.getReference("staffTotp").child(uid).setValue(
            mapOf(
                "totpEnabled" to true,
                "totpSecret" to secret,
                "totpEnrolledAt" to System.currentTimeMillis()
            )
        ).await()
    }

    suspend fun disableTotp(uid: String): Result<Unit> = runCatching {
        val db = database ?: error("Firebase not configured")
        db.getReference("staffTotp").child(uid).setValue(
            mapOf(
                "totpEnabled" to false,
                "totpSecret" to null
            )
        ).await()
    }

    private fun parseStaffSnapshot(
        uid: String,
        fallbackEmail: String,
        snap: DataSnapshot
    ): StaffUser? {
        val roleStr = snap.child("role").getValue(String::class.java)
        val role = StaffRole.fromWire(roleStr) ?: return null
        val active = snap.child("active").getValue(Boolean::class.java) ?: false
        val email = snap.child("email").getValue(String::class.java) ?: fallbackEmail
        val name = snap.child("name").getValue(String::class.java) ?: email.substringBefore("@")
        val canCorrect = snap.child("canCorrectAttendance").getValue(Boolean::class.java) ?: false
        val totpEnabled = snap.child("totpEnabled").getValue(Boolean::class.java) ?: false
        val totpSecret = snap.child("totpSecret").getValue(String::class.java)
        val createdAt = (snap.child("createdAt").value as? Number)?.toLong() ?: 0L
        val createdBy = snap.child("createdBy").getValue(String::class.java) ?: ""
        return StaffUser(
            uid = uid,
            email = email,
            name = name,
            role = role,
            active = active,
            canCorrectAttendance = canCorrect,
            totpEnabled = totpEnabled,
            totpSecret = totpSecret,
            createdAt = createdAt,
            createdBy = createdBy
        )
    }
}
