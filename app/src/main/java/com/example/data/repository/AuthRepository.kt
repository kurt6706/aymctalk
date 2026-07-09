package com.example.data.repository

import com.example.data.model.ClubRank
import com.example.data.model.User
import com.example.data.model.UserStatus
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.tasks.await

interface IAuthRepository {
    val currentUser: Flow<User?>
    suspend fun loginWithEmail(email: String, passcode: String): Result<User>
    suspend fun signUpWithEmail(email: String, passcode: String): Result<User>
    suspend fun loginWithGoogle(email: String, displayName: String): Result<User>
    suspend fun logout()
}

class AuthRepository : IAuthRepository {
    private val firebaseAuth: FirebaseAuth? by lazy {
        try {
            FirebaseAuth.getInstance()
        } catch (e: Exception) {
            null
        }
    }

    private val _currentUser = MutableStateFlow<User?>(null)
    override val currentUser: Flow<User?> = _currentUser

    override suspend fun loginWithEmail(email: String, passcode: String): Result<User> {
        // Kurt / 123 admin account override
        if (email.trim() == "kurt" && passcode == "123") {
            val adminUser = User(
                id = "user_admin_kurt",
                username = "kurt",
                nickname = "Kurt (Admin)",
                rank = ClubRank.ADMIN,
                status = UserStatus.ONLINE,
                customStatus = "Admin Engine Started 🛠️"
            )
            _currentUser.value = adminUser
            return Result.success(adminUser)
        }

        val auth = firebaseAuth ?: return Result.failure(IllegalStateException("Firebase Auth is not available"))
        return try {
            val authResult = auth.signInWithEmailAndPassword(email, passcode).await()
            val fbUser = authResult.user ?: throw Exception("Login failed: User is null")
            val user = User(
                id = fbUser.uid,
                username = fbUser.email?.substringBefore("@") ?: "user",
                nickname = fbUser.displayName ?: fbUser.email?.substringBefore("@") ?: "Member",
                rank = ClubRank.MEMBER,
                status = UserStatus.ONLINE,
                customStatus = "Ready to Ride 🏍️"
            )
            _currentUser.value = user
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun signUpWithEmail(email: String, passcode: String): Result<User> {
        val auth = firebaseAuth ?: return Result.failure(IllegalStateException("Firebase Auth is not available"))
        return try {
            val authResult = auth.createUserWithEmailAndPassword(email, passcode).await()
            val fbUser = authResult.user ?: throw Exception("Registration failed: User is null")
            val user = User(
                id = fbUser.uid,
                username = fbUser.email?.substringBefore("@") ?: "user",
                nickname = fbUser.displayName ?: fbUser.email?.substringBefore("@") ?: "Member",
                rank = ClubRank.MEMBER,
                status = UserStatus.ONLINE,
                customStatus = "Ready to Ride 🏍️"
            )
            _currentUser.value = user
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun loginWithGoogle(email: String, displayName: String): Result<User> {
        val auth = firebaseAuth
        return try {
            val currentFbUser = auth?.currentUser
            val uid = currentFbUser?.uid ?: "user_gg_${email.substringBefore("@")}"
            val user = User(
                id = uid,
                username = email.substringBefore("@"),
                nickname = displayName.ifBlank { email.substringBefore("@") },
                rank = ClubRank.MEMBER,
                status = UserStatus.ONLINE,
                customStatus = "Connected via Google 🌐"
            )
            _currentUser.value = user
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun logout() {
        try {
            firebaseAuth?.signOut()
        } catch (e: Exception) {
            // Ignored
        }
        _currentUser.value = null
    }
}
