package com.example.notebookia._4_Veri_Ve_Senkronizasyon

/** Google hesabıyla Firebase oturumu açar; Gemini API'sine Google giriş belirteci vermez. */
import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.tasks.await
import java.io.IOException

internal data class HesapBilgisi(val uid: String, val ad: String, val eposta: String)

internal class GoogleHesapYoneticisi(private val context: Context) {
    fun aktifHesap(): HesapBilgisi? = runCatching {
        firebaseAuth().currentUser?.toHesapBilgisi()
    }.getOrNull()

    suspend fun googleIleGiris(activity: Activity): HesapBilgisi {
        val auth = firebaseAuth()
        val webClientId = webClientId()
        val option = GetGoogleIdOption.Builder()
            .setServerClientId(webClientId)
            .setFilterByAuthorizedAccounts(false)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()
        val credential = CredentialManager.create(context).getCredential(activity, request).credential
        if (credential !is CustomCredential || credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            throw IOException("Google hesabı seçilemedi. Tekrar deneyin.")
        }
        val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
        val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
        return (auth.signInWithCredential(firebaseCredential).await().user
            ?: throw IOException("Google oturumu açılamadı.")).toHesapBilgisi()
    }

    suspend fun cikis() {
        val auth = firebaseAuth()
        auth.signOut()
        runCatching {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
    }

    private fun firebaseAuth(): FirebaseAuth {
        if (FirebaseApp.getApps(context).isEmpty() && FirebaseApp.initializeApp(context) == null) {
            throw IOException("Firebase ayarlı değil. Firebase Console'dan google-services.json ekleyin.")
        }
        return FirebaseAuth.getInstance()
    }

    private fun webClientId(): String {
        val id = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (id == 0) throw IOException("Google Web OAuth istemcisi eksik. Güncel google-services.json ekleyin.")
        return context.getString(id).takeIf(String::isNotBlank)
            ?: throw IOException("Google Web OAuth istemci kimliği boş.")
    }

    private fun FirebaseUser.toHesapBilgisi() = HesapBilgisi(
        uid = uid,
        ad = displayName.orEmpty(),
        eposta = email.orEmpty(),
    )
}
