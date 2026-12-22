package com.duygy.damjalary

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID

class MainActivity : ComponentActivity() {
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val credentialManager by lazy { CredentialManager.create(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = androidx.compose.ui.graphics.Color(0xFFB7C7FF),
                    secondary = androidx.compose.ui.graphics.Color(0xFFB7DCCB),
                    background = androidx.compose.ui.graphics.Color(0xFF10131A),
                    surface = androidx.compose.ui.graphics.Color(0xFF191E28)
                )
            ) {
                var currentUser by remember { mutableStateOf(auth.currentUser) }
                var busy by remember { mutableStateOf(false) }
                var error by remember { mutableStateOf<String?>(null) }
                val scope = rememberCoroutineScope()

                DisposableEffect(Unit) {
                    val listener = FirebaseAuth.AuthStateListener { currentUser = it.currentUser }
                    auth.addAuthStateListener(listener)
                    onDispose { auth.removeAuthStateListener(listener) }
                }

                if (currentUser == null) {
                    LoginScreen(
                        busy = busy,
                        error = error,
                        onGoogleSignIn = {
                            scope.launch {
                                busy = true
                                error = null
                                try {
                                    val googleOption = GetGoogleIdOption.Builder()
                                        .setFilterByAuthorizedAccounts(false)
                                        .setServerClientId(getString(R.string.default_web_client_id))
                                        .setAutoSelectEnabled(false)
                                        .build()
                                    val request = GetCredentialRequest.Builder()
                                        .addCredentialOption(googleOption)
                                        .build()
                                    val result = credentialManager.getCredential(
                                        context = this@MainActivity,
                                        request = request
                                    )
                                    val credential = result.credential
                                    if (credential is CustomCredential &&
                                        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                                    ) {
                                        val googleToken = GoogleIdTokenCredential.createFrom(credential.data)
                                        val firebaseCredential = GoogleAuthProvider.getCredential(
                                            googleToken.idToken, null
                                        )
                                        auth.signInWithCredential(firebaseCredential).await()
                                    } else {
                                        error = "Google hasaby saýlap bilmediň. Gaýtadan synanyş."
                                    }
                                } catch (e: GetCredentialException) {
                                    error = "Giriş amala aşmady: ${e.localizedMessage ?: "Gaýtadan synanyş."}"
                                } catch (e: Exception) {
                                    error = e.localizedMessage ?: "Näsazlyk ýüze çykdy."
                                } finally {
                                    busy = false
                                }
                            }
                        }
                    )
                } else {
                    FeedScreen(
                        user = currentUser!!,
                        onSignOut = {
                            scope.launch {
                                auth.signOut()
                                try { credentialManager.clearCredentialState(
                                    androidx.credentials.ClearCredentialStateRequest()
                                ) } catch (_: Exception) { }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun LoginScreen(
    busy: Boolean,
    error: String?,
    onGoogleSignIn: () -> Unit
) {
    Surface(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                Text("S", modifier = Modifier.padding(horizontal = 28.dp, vertical = 16.dp),
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.height(22.dp))
            Text("Duygy damjalary", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(
                "Gowy sözleri paýlaş, ylham al we beýlekileriň pikirlerini oka.",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(28.dp))
            Button(onClick = onGoogleSignIn, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text("Google bilen dowam et")
            }
            if (error != null) {
                Spacer(Modifier.height(12.dp))
                Text(error, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(16.dp))
            Text("Dowam etmek bilen jemgyýetçilik düzgünlerine razylaşýarsyň.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center)
        }
    }
}

private data class Quote(
    val id: String,
    val text: String,
    val authorName: String,
    val authorUid: String,
    val likesCount: Long
)

private data class Comment(
    val id: String,
    val authorUid: String,
    val authorName: String,
    val text: String
)

private object QuoteRepository {
    private val db get() = FirebaseFirestore.getInstance()

    fun listenQuotes(onChange: (List<Quote>) -> Unit, onError: (String) -> Unit): ListenerRegistration {
        return db.collection("quotes")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onError(error.localizedMessage ?: "Maglumatlary alyp bolmady.")
                    return@addSnapshotListener
                }
                val quotes = snapshot?.documents.orEmpty().map { doc ->
                    Quote(
                        id = doc.id,
                        text = doc.getString("text").orEmpty(),
                        authorName = doc.getString("authorName") ?: "Ulanyjy",
                        authorUid = doc.getString("authorUid").orEmpty(),
                        likesCount = doc.getLong("likesCount") ?: 0L
                    )
                }
                onChange(quotes)
            }
    }

    suspend fun addQuote(text: String, user: FirebaseUser) {
        db.collection("quotes").add(
            mapOf(
                "text" to text.trim(),
                "authorName" to (user.displayName ?: user.email?.substringBefore("@") ?: "Ulanyjy"),
                "authorUid" to user.uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "likesCount" to 0L
            )
        ).await()
    }

    suspend fun toggleLike(quoteId: String, uid: String) {
        val quoteRef = db.collection("quotes").document(quoteId)
        val likeRef = quoteRef.collection("likes").document(uid)
        db.runTransaction { transaction ->
            val like = transaction.get(likeRef)
            val quote = transaction.get(quoteRef)
            val current = quote.getLong("likesCount") ?: 0L
            if (like.exists()) {
                transaction.delete(likeRef)
                transaction.update(quoteRef, "likesCount", (current - 1).coerceAtLeast(0))
            } else {
                transaction.set(likeRef, mapOf("uid" to uid, "createdAt" to FieldValue.serverTimestamp()))
                transaction.update(quoteRef, "likesCount", current + 1)
            }
        }.await()
    }

    fun listenLiked(quoteId: String, uid: String, onChange: (Boolean) -> Unit): ListenerRegistration =
        db.collection("quotes").document(quoteId).collection("likes").document(uid)
            .addSnapshotListener { snapshot, _ -> onChange(snapshot?.exists() == true) }

    fun listenComments(quoteId: String, onChange: (List<Comment>) -> Unit): ListenerRegistration =
        db.collection("quotes").document(quoteId).collection("comments")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, _ ->
                onChange(snapshot?.documents.orEmpty().map {
                    Comment(
                        it.id,
                        it.getString("authorUid").orEmpty(),
                        it.getString("authorName") ?: "Ulanyjy",
                        it.getString("text").orEmpty()
                    )
                })
            }

    suspend fun addComment(quoteId: String, text: String, user: FirebaseUser) {
        db.collection("quotes").document(quoteId).collection("comments").add(
            mapOf(
                "text" to text.trim(),
                "authorUid" to user.uid,
                "authorName" to (user.displayName ?: "Ulanyjy"),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    fun listenAdmin(uid: String, onChange: (Boolean) -> Unit): ListenerRegistration =
        db.collection("admins").document(uid)
            .addSnapshotListener { snapshot, _ -> onChange(snapshot?.exists() == true) }

    suspend fun deleteComment(quoteId: String, commentId: String) {
        db.collection("quotes").document(quoteId).collection("comments")
            .document(commentId).delete().await()
    }

    suspend fun deleteQuote(quoteId: String) {
        db.collection("quotes").document(quoteId).delete().await()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeedScreen(user: FirebaseUser, onSignOut: () -> Unit) {
    var quotes by remember { mutableStateOf(emptyList<Quote>()) }
    var newQuote by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var selectedQuote by remember { mutableStateOf<Quote?>(null) }
    val scope = rememberCoroutineScope()
    var isAdmin by remember { mutableStateOf(false) }

    DisposableEffect(user.uid) {
        val registration = QuoteRepository.listenAdmin(user.uid) { isAdmin = it }
        onDispose { registration.remove() }
    }

    DisposableEffect(Unit) {
        val registration = QuoteRepository.listenQuotes(
            onChange = { quotes = it },
            onError = { message = it }
        )
        onDispose { registration.remove() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Duygy damjalary", fontWeight = FontWeight.Bold)
                        Text("Umumy sözler lentasy", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                actions = {
                    IconButton(onClick = onSignOut) {
                        Icon(Icons.Default.ExitToApp, contentDescription = "Çykmak")
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("Täze söz paýlaş", style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = newQuote,
                        onValueChange = { if (it.length <= 500) newQuote = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Şu gün nähili söz paýlaşmak isleýärsiň?") },
                        minLines = 2,
                        maxLines = 5,
                        supportingText = { Text("${newQuote.length}/500") }
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            scope.launch {
                                loading = true
                                try {
                                    QuoteRepository.addQuote(newQuote, user)
                                    newQuote = ""
                                    message = "Sözüň paýlaşyldy."
                                } catch (e: Exception) {
                                    message = e.localizedMessage ?: "Ýüklemek başartmady."
                                } finally { loading = false }
                            }
                        },
                        enabled = newQuote.isNotBlank() && !loading,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        if (loading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Paýlaş")
                    }
                }
            }

            if (message != null) {
                Text(message!!, modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
                    color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
            }

            if (quotes.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Entäk söz ýok. Ilkinji sözi sen paýlaş!",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(quotes, key = { it.id }) { quote ->
                        QuoteCard(
                            quote = quote,
                            uid = user.uid,
                            isMine = isAdmin || quote.authorUid == user.uid,
                            onLike = {
                                scope.launch {
                                    try { QuoteRepository.toggleLike(quote.id, user.uid) }
                                    catch (e: Exception) { message = e.localizedMessage }
                                }
                            },
                            onComments = { selectedQuote = quote },
                            onDelete = {
                                scope.launch {
                                    try { QuoteRepository.deleteQuote(quote.id) }
                                    catch (e: Exception) { message = e.localizedMessage }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (selectedQuote != null) {
        CommentsDialog(
            quote = selectedQuote!!,
            user = user,
            isAdmin = isAdmin,
            onDismiss = { selectedQuote = null }
        )
    }
}

@Composable
private fun QuoteCard(
    quote: Quote,
    uid: String,
    isMine: Boolean,
    onLike: () -> Unit,
    onComments: () -> Unit,
    onDelete: () -> Unit
) {
    var liked by remember(quote.id) { mutableStateOf(false) }
    DisposableEffect(quote.id, uid) {
        val registration = QuoteRepository.listenLiked(quote.id, uid) { liked = it }
        onDispose { registration.remove() }
    }
    Card(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(quote.authorName.take(1).uppercase(),
                        modifier = Modifier.padding(10.dp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Text(quote.authorName, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f))
                if (isMine) {
                    TextButton(onClick = onDelete) { Text("Poz") }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("“${quote.text}”", style = MaterialTheme.typography.titleMedium,
                lineHeight = MaterialTheme.typography.titleMedium.lineHeight)
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onLike) {
                    Icon(if (liked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (liked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(5.dp))
                    Text("${quote.likesCount}")
                }
                TextButton(onClick = onComments) {
                    Icon(Icons.Default.MailOutline, contentDescription = "Komment")
                    Spacer(Modifier.width(5.dp))
                    Text("Komment")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommentsDialog(quote: Quote, user: FirebaseUser, isAdmin: Boolean, onDismiss: () -> Unit) {
    var comments by remember(quote.id) { mutableStateOf(emptyList<Comment>()) }
    var text by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    DisposableEffect(quote.id) {
        val registration = QuoteRepository.listenComments(quote.id) { comments = it }
        onDispose { registration.remove() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kommentler") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Text("“${quote.text}”", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                if (comments.isEmpty()) {
                    Text("Entäk komment ýok.", style = MaterialTheme.typography.bodySmall)
                } else {
                    LazyColumn(Modifier.heightIn(max = 220.dp)) {
                        items(comments, key = { it.id }) { comment ->
                            Column(Modifier.padding(vertical = 6.dp)) {
                                Text(comment.authorName, fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.labelMedium)
                                Text(comment.text, style = MaterialTheme.typography.bodyMedium)
                                if (isAdmin || comment.authorUid == user.uid) {
                                    TextButton(onClick = {
                                        scope.launch {
                                            try { QuoteRepository.deleteComment(quote.id, comment.id) }
                                            catch (_: Exception) { }
                                        }
                                    }) { Text("Poz") }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 300) text = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Komment ýaz...") },
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = text.isNotBlank() && !sending,
                onClick = {
                    scope.launch {
                        sending = true
                        try {
                            QuoteRepository.addComment(quote.id, text, user)
                            text = ""
                        } finally { sending = false }
                    }
                }
            ) { Text("Iber") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Ýap") } }
    )
}
