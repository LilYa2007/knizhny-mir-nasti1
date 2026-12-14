package ru.nastya.bookworld

import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

data class Book(
    val id: Long, val title: String, val author: String,
    val genre: String, val status: String, val rating: Int,
    val note: String, val cover: String, val favorite: Boolean
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BookWorldApp() }
    }
}

private val blush = Color(0xFFF7E5E8)
private val rose = Color(0xFFB96F83)
private val cream = Color(0xFFFFFAF2)

@Composable
fun BookWorldApp() {
    val context = LocalContext.current
    var books by remember { mutableStateOf(loadBooks(context)) }
    var showAdd by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    fun update(next: List<Book>) {
        books = next
        saveBooks(context, next)
    }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = rose, secondary = Color(0xFFD8A7AE),
            background = cream, surface = Color.White
        )
    ) {
        Scaffold(
            containerColor = cream,
            floatingActionButton = {
                FloatingActionButton(onClick = { showAdd = true }, containerColor = rose, contentColor = Color.White) {
                    Icon(Icons.Default.Add, contentDescription = "Добавить книгу")
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(20.dp)) {
                Text("Книжный мир", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = rose)
                Text("маленькая библиотека Насти ♡", color = Color(0xFF9A777C))
                Spacer(Modifier.height(18.dp))
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    label = { Text("Найти книгу или автора") },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
                    singleLine = true
                )
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Stat("Всего книг", books.size.toString())
                    Stat("Прочитано", books.count { it.status == "Прочитана" }.toString())
                    Stat("Избранное", books.count { it.favorite }.toString())
                }
                Spacer(Modifier.height(18.dp))
                Text("Мои книжные полки", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF76545B))
                Spacer(Modifier.height(8.dp))
                if (books.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Здесь пока пусто.\nНажми «+», чтобы добавить первую книгу ♡", color = Color.Gray)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(books.filter { it.title.contains(query, true) || it.author.contains(query, true) }, key = { it.id }) { book ->
                            BookCard(
                                book,
                                onFavorite = { update(books.map { if (it.id == book.id) it.copy(favorite = !it.favorite) else it }) },
                                onDelete = { update(books.filterNot { it.id == book.id }) }
                            )
                        }
                    }
                }
            }
        }
        if (showAdd) AddBookDialog(
            onDismiss = { showAdd = false },
            onSave = { update(books + it); showAdd = false }
        )
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column(Modifier.background(blush, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = rose)
        Text(label, fontSize = 11.sp, color = Color(0xFF76545B))
    }
}

@Composable
private fun BookCard(book: Book, onFavorite: () -> Unit, onDelete: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(book.title, fontWeight = FontWeight.Bold, color = Color(0xFF684A50))
                Text(book.author, color = Color.Gray, fontSize = 13.sp)
                Text("${book.genre} • ${book.status}", color = rose, fontSize = 12.sp)
                if (book.rating > 0) Text("Оценка: ${"★".repeat(book.rating)}", color = rose)
                if (book.note.isNotBlank()) Text(book.note, color = Color.DarkGray, fontSize = 12.sp)
            }
            IconButton(onClick = onFavorite) { Icon(Icons.Default.Favorite, contentDescription = "Избранное", tint = if (book.favorite) rose else Color.LightGray) }
            IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, contentDescription = "Удалить", tint = Color.Gray) }
        }
    }
}

@Composable
private fun AddBookDialog(onDismiss: () -> Unit, onSave: (Book) -> Unit) {
    var title by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("Романтика") }
    var status by remember { mutableStateOf("Хочу прочитать") }
    var rating by remember { mutableStateOf(0f) }
    var note by remember { mutableStateOf("") }
    var cover by remember { mutableStateOf("") }
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) cover = copyCover(context, uri)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новая книга ♡", color = rose, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Название") }, singleLine = true)
                OutlinedTextField(author, { author = it }, label = { Text("Автор") }, singleLine = true)
                OutlinedTextField(genre, { genre = it }, label = { Text("Жанр") }, singleLine = true)
                OutlinedTextField(status, { status = it }, label = { Text("Статус чтения") }, singleLine = true)
                Text("Оценка: ${rating.toInt()} из 5")
                Slider(value = rating, onValueChange = { rating = it }, valueRange = 0f..5f, steps = 4)
                OutlinedTextField(note, { note = it }, label = { Text("Заметка или цитата") })
                OutlinedButton(onClick = { picker.launch("image/*") }) { Text(if (cover.isBlank()) "Выбрать обложку" else "Обложка добавлена") }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isNotBlank()) onSave(Book(System.currentTimeMillis(), title, author, genre, status, rating.toInt(), note, cover, false))
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

private fun copyCover(context: Context, uri: Uri): String = try {
    val file = java.io.File(context.filesDir, "cover_${System.currentTimeMillis()}.jpg")
    context.contentResolver.openInputStream(uri)?.use { input -> file.outputStream().use { input.copyTo(it) } }
    file.absolutePath
} catch (_: Exception) { "" }

private fun saveBooks(context: Context, books: List<Book>) {
    val array = JSONArray()
    books.forEach { b ->
        array.put(JSONObject().apply {
            put("id", b.id); put("title", b.title); put("author", b.author)
            put("genre", b.genre); put("status", b.status); put("rating", b.rating)
            put("note", b.note); put("cover", b.cover); put("favorite", b.favorite)
        })
    }
    context.getSharedPreferences("library", Context.MODE_PRIVATE).edit().putString("books", array.toString()).apply()
}

private fun loadBooks(context: Context): List<Book> = try {
    val array = JSONArray(context.getSharedPreferences("library", Context.MODE_PRIVATE).getString("books", "[]"))
    (0 until array.length()).map { i ->
        val o = array.getJSONObject(i)
        Book(o.optLong("id"), o.optString("title"), o.optString("author"), o.optString("genre"),
            o.optString("status"), o.optInt("rating"), o.optString("note"), o.optString("cover"), o.optBoolean("favorite"))
    }
} catch (_: Exception) { emptyList() }
