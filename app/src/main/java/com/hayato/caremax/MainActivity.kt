package com.hayato.caremax

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.util.Locale

// 🌟 感情の定義
enum class CareMaxEmotion {
    NEUTRAL, HAPPY, SAD, ANGRY, THINKING, ERROR
}

// 🌟 メッセージデータクラス
data class ChatMessage(
    val text: String?,
    val imageBitmap: Bitmap? = null,
    val isUser: Boolean,
    val emotion: CareMaxEmotion = CareMaxEmotion.NEUTRAL
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFFFAFAFA)
                ) {
                    CareMaxApp()
                }
            }
        }
    }
}

@Composable
fun CareMaxApp() {
    var currentScreen by remember { mutableStateOf("home") }

    when (currentScreen) {
        "home" -> CareMaxHomeScreen(
            onChatButtonClicked = { currentScreen = "chat" },
            onSettingsButtonClicked = { currentScreen = "settings" }
        )
        "chat" -> ChatScreen(
            onBackButtonClicked = { currentScreen = "home" }
        )
        "settings" -> ProfileScreen(
            onBackButtonClicked = { currentScreen = "home" }
        )
    }
}

// 🏠 ホーム画面
@Composable
fun CareMaxHomeScreen(onChatButtonClicked: () -> Unit, onSettingsButtonClicked: () -> Unit) {
    val context = LocalContext.current
    val sharedPref = remember { context.getSharedPreferences("CareMaxPrefs", Context.MODE_PRIVATE) }
    val userName by remember { mutableStateOf(sharedPref.getString("user_name", "ユーザー") ?: "ユーザー") }
    val currentSymptom by remember { mutableStateOf(sharedPref.getString("symptom", "捻挫") ?: "捻挫") }

    var capturedImage by remember { mutableStateOf<Bitmap?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? -> capturedImage = bitmap }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(modifier = Modifier.width(48.dp))
            Text("ケアマックス", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4FC3F7))
            IconButton(onClick = onSettingsButtonClicked) {
                Icon(imageVector = Icons.Filled.Settings, contentDescription = "設定", tint = Color.Gray)
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("サポート中：$currentSymptom", modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), color = Color.DarkGray, fontWeight = FontWeight.Bold)
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                Text("${userName}さん、お薬を飲む時間ですよ。\nお水と一緒に飲んでくださいね。", modifier = Modifier.padding(16.dp), textAlign = TextAlign.Center, color = Color.DarkGray)
            }

            if (capturedImage != null) {
                Image(bitmap = capturedImage!!.asImageBitmap(), contentDescription = "撮った写真", modifier = Modifier.size(200.dp))
            } else {
                Image(painter = painterResource(id = android.R.drawable.ic_menu_camera), contentDescription = "ケアマックス", modifier = Modifier.size(200.dp))
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = { cameraLauncher.launch(null) }, modifier = Modifier.fillMaxWidth().height(56.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5252)), shape = RoundedCornerShape(12.dp)) {
                Text("カメラでスキャン（初期対応）", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Button(onClick = onChatButtonClicked, modifier = Modifier.fillMaxWidth().height(56.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4FC3F7)), shape = RoundedCornerShape(12.dp)) {
                Text("チャット・音声で相談する", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Button(onClick = { /* TODO */ }, modifier = Modifier.fillMaxWidth().height(56.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF81C784)), shape = RoundedCornerShape(12.dp)) {
                Text("「ケアマックス、もう大丈夫だよ」", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ⚙ 設定・プロフィール画面
@Composable
fun ProfileScreen(onBackButtonClicked: () -> Unit) {
    val context = LocalContext.current
    val sharedPref = remember { context.getSharedPreferences("CareMaxPrefs", Context.MODE_PRIVATE) }

    var nameInput by remember { mutableStateOf(sharedPref.getString("user_name", "ユーザー") ?: "ユーザー") }
    var symptomInput by remember { mutableStateOf(sharedPref.getString("symptom", "捻挫") ?: "捻挫") }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFFAFAFA))) {
        Surface(color = Color.White, shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                TextButton(onClick = onBackButtonClicked) {
                    Text("＜ 戻る", color = Color(0xFF4FC3F7), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text("プロフィール・設定", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }

        Column(modifier = Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text("お名前") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = symptomInput, onValueChange = { symptomInput = it }, label = { Text("現在のケガ・症状（例：捻挫、腰痛）") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.weight(1f))
            Button(
                onClick = {
                    sharedPref.edit().apply {
                        putString("user_name", nameInput)
                        putString("symptom", symptomInput)
                        apply()
                    }
                    onBackButtonClicked()
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4FC3F7)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("設定を保存する", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

fun analyzeEmotion(text: String): CareMaxEmotion {
    val lowerText = text.lowercase()
    return when {
        lowerText.contains("error") || lowerText.contains("エラー") -> CareMaxEmotion.ERROR
        lowerText.contains("おめでとう") || lowerText.contains("素晴らしい") || lowerText.contains("健康") || lowerText.contains("よかった") || lowerText.contains("改善") -> CareMaxEmotion.HAPPY
        lowerText.contains("痛い") || lowerText.contains("辛い") || lowerText.contains("悲しい") || lowerText.contains("心配") -> CareMaxEmotion.SAD
        lowerText.contains("無視") || lowerText.contains("危険") || lowerText.contains("ダメ") || lowerText.contains("怒る") -> CareMaxEmotion.ANGRY
        lowerText.contains("興味深い") || lowerText.contains("発見") || lowerText.contains("考える") -> CareMaxEmotion.THINKING
        else -> CareMaxEmotion.NEUTRAL
    }
}

@Composable
fun CareMaxIcon(emotion: CareMaxEmotion, modifier: Modifier = Modifier) {
    val iconRes = when (emotion) {
        CareMaxEmotion.NEUTRAL -> android.R.drawable.ic_menu_camera
        CareMaxEmotion.HAPPY -> android.R.drawable.ic_input_add
        CareMaxEmotion.SAD -> android.R.drawable.ic_menu_delete
        CareMaxEmotion.ANGRY -> android.R.drawable.ic_menu_close_clear_cancel
        CareMaxEmotion.THINKING -> android.R.drawable.ic_menu_help
        CareMaxEmotion.ERROR -> android.R.drawable.ic_menu_report_image
    }
    Image(painter = painterResource(id = iconRes), contentDescription = "表情", modifier = modifier.size(48.dp).background(Color.DarkGray, CircleShape).padding(4.dp))
}

@Composable
fun ChatBubble(message: ChatMessage) {
    if (!message.isUser) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start, verticalAlignment = Alignment.CenterVertically) {
            CareMaxIcon(emotion = message.emotion, modifier = Modifier.padding(end = 8.dp))
            Surface(color = Color.White, shape = RoundedCornerShape(16.dp), shadowElevation = 2.dp, modifier = Modifier.widthIn(max = 280.dp)) {
                message.text?.let { Text(text = it, modifier = Modifier.padding(12.dp), color = Color.DarkGray) }
            }
        }
    } else {
        Row(modifier = Modifier.fillMaxWidth().padding(start = 64.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.Top) {
            Column(horizontalAlignment = Alignment.End) {
                message.imageBitmap?.let {
                    Image(bitmap = it.asImageBitmap(), contentDescription = "写真", modifier = Modifier.size(150.dp).clip(RoundedCornerShape(16.dp)).padding(bottom = 8.dp), contentScale = ContentScale.Crop)
                }
                Surface(color = Color(0xFF4FC3F7), shape = RoundedCornerShape(16.dp), shadowElevation = 2.dp, modifier = Modifier.widthIn(max = 280.dp)) {
                    message.text?.let { if (it.isNotBlank()) { Text(text = it, modifier = Modifier.padding(12.dp), color = Color.White) } }
                }
            }
        }
    }
}

fun Context.getBitmapFromUri(uri: Uri): Bitmap? {
    var inputStream: InputStream? = null
    return try { inputStream = contentResolver.openInputStream(uri); BitmapFactory.decodeStream(inputStream) } catch (e: Exception) { null } finally { inputStream?.close() }
}

// 💬 チャット画面（記憶保持対応）
@Composable
fun ChatScreen(onBackButtonClicked: () -> Unit) {
    var messages by remember { mutableStateOf(listOf<ChatMessage>()) }
    var inputText by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var selectedImageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val listState = rememberLazyListState()

    val sharedPref = remember { context.getSharedPreferences("CareMaxPrefs", Context.MODE_PRIVATE) }
    val userName = sharedPref.getString("user_name", "ユーザー") ?: "ユーザー"
    val symptom = sharedPref.getString("symptom", "捻挫") ?: "捻挫"

    // 🌟 履歴を保存する関数
    fun saveChatHistory(newMessages: List<ChatMessage>) {
        try {
            val jsonArray = JSONArray()
            for (msg in newMessages) {
                val jsonObj = JSONObject()
                jsonObj.put("text", msg.text ?: "")
                jsonObj.put("isUser", msg.isUser)
                jsonObj.put("emotion", msg.emotion.name)
                jsonArray.put(jsonObj)
            }
            sharedPref.edit().putString("chat_history", jsonArray.toString()).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // 🌟 画面を開いた時に履歴を読み込む
    LaunchedEffect(Unit) {
        val historyStr = sharedPref.getString("chat_history", "[]")
        try {
            val jsonArray = JSONArray(historyStr)
            val loadedMessages = mutableListOf<ChatMessage>()
            for (i in 0 until jsonArray.length()) {
                val jsonObj = jsonArray.getJSONObject(i)
                loadedMessages.add(
                    ChatMessage(
                        text = jsonObj.getString("text"),
                        isUser = jsonObj.getBoolean("isUser"),
                        emotion = CareMaxEmotion.valueOf(jsonObj.getString("emotion"))
                    )
                )
            }
            messages = loadedMessages
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        val textToSpeech = TextToSpeech(context) { status -> if (status == TextToSpeech.SUCCESS) tts?.language = Locale.JAPANESE }
        tts = textToSpeech
        onDispose { textToSpeech.stop(); textToSpeech.shutdown() }
    }

    val speechRecognizerLauncher = rememberLauncherForActivityResult(contract = ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            if (!matches.isNullOrEmpty()) inputText = matches[0]
        }
    }

    val generativeModel = remember {
        GenerativeModel(
            modelName = "gemini-2.5-flash",
            apiKey = "",
            systemInstruction = content {
                text("""
                    あなたは高齢者やケガをした人を優しくサポートする「ケアマックス」という名前のAIアシスタントです。
                    現在対話しているユーザーの名前は「${userName}」さんです。
                    ユーザーが現在抱えているケガや症状は「${symptom}」です。
                    返答の際には、必ず「${userName}さん」と名前で呼びかけ、現在の症状（${symptom}）に寄り添ったアドバイスをしてください。
                """.trimIndent())
            }
        )
    }

    val chatSession = remember { generativeModel.startChat() }
    val cameraLauncher = rememberLauncherForActivityResult(contract = ActivityResultContracts.TakePicturePreview()) { bitmap: Bitmap? -> if (bitmap != null) selectedImageBitmap = bitmap }
    val galleryLauncher = rememberLauncherForActivityResult(contract = ActivityResultContracts.PickVisualMedia()) { uri: Uri? -> if (uri != null) selectedImageBitmap = context.getBitmapFromUri(uri) }

    LaunchedEffect(messages) { if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1) }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFFAFAFA))) {
        Surface(color = Color.White, shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onBackButtonClicked) { Text("＜ 戻る", color = Color(0xFF4FC3F7), fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ケアマックス", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                // 🌟 履歴クリアボタン
                IconButton(onClick = {
                    messages = emptyList()
                    saveChatHistory(emptyList())
                }) {
                    Icon(painterResource(id = android.R.drawable.ic_menu_delete), contentDescription = "履歴消去", tint = Color.LightGray)
                }
            }
        }

        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp), contentPadding = PaddingValues(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), state = listState) {
            items(messages) { message -> ChatBubble(message = message) }
            if (isLoading) { item { Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) { CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color(0xFF4FC3F7), strokeWidth = 2.dp) } } }
        }

        Surface(color = Color.White, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                selectedImageBitmap?.let {
                    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).height(100.dp).background(Color.LightGray, RoundedCornerShape(8.dp)), contentAlignment = Alignment.CenterEnd) {
                        Image(bitmap = it.asImageBitmap(), contentDescription = "プレビュー", modifier = Modifier.fillMaxHeight().clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Fit)
                        Icon(imageVector = Icons.Filled.Close, contentDescription = "消す", tint = Color.White, modifier = Modifier.padding(4.dp).size(24.dp).background(Color.Gray, CircleShape).clickable { selectedImageBitmap = null })
                    }
                }

                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { cameraLauncher.launch(null) }, modifier = Modifier.size(36.dp)) { Icon(painterResource(id = android.R.drawable.ic_menu_camera), contentDescription = "カメラ", tint = Color(0xFF4FC3F7)) }
                    IconButton(onClick = { galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.size(36.dp)) { Icon(painterResource(id = android.R.drawable.ic_menu_gallery), contentDescription = "ギャラリー", tint = Color(0xFF4FC3F7)) }
                    IconButton(onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply { putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM); putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ja-JP") }
                        try { speechRecognizerLauncher.launch(intent) } catch (e: Exception) { }
                    }, modifier = Modifier.size(36.dp)) { Icon(painterResource(id = android.R.drawable.ic_btn_speak_now), contentDescription = "マイク", tint = Color(0xFFFF5252)) }

                    Spacer(modifier = Modifier.width(4.dp))

                    OutlinedTextField(value = inputText, onValueChange = { inputText = it }, modifier = Modifier.weight(1f), placeholder = { Text("メッセージ...") }, shape = RoundedCornerShape(24.dp), enabled = !isLoading, singleLine = true)
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if ((inputText.isNotBlank() || selectedImageBitmap != null) && !isLoading) {
                                val userText = inputText
                                val imageBitmap = selectedImageBitmap
                                messages = messages + ChatMessage(userText, imageBitmap, isUser = true)
                                saveChatHistory(messages) // 🌟 送信時に保存

                                inputText = ""
                                selectedImageBitmap = null
                                isLoading = true

                                coroutineScope.launch {
                                    try {
                                        val inputContent = content {
                                            if (userText.isNotBlank()) text(userText)
                                            imageBitmap?.let { image(it) }
                                        }
                                        val response = chatSession.sendMessage(inputContent)
                                        val aiText = response.text ?: "うまく答えられませんでした。"
                                        val aiEmotion = analyzeEmotion(aiText)

                                        messages = messages + ChatMessage(aiText, isUser = false, emotion = aiEmotion)
                                        saveChatHistory(messages) // 🌟 受信時にも保存

                                        tts?.speak(aiText, TextToSpeech.QUEUE_FLUSH, null, null)
                                    } catch (e: Exception) {
                                        val errorText = "エラーが発生しました。ネットワークまたはAPIキーを確認してください。"
                                        messages = messages + ChatMessage(errorText, isUser = false, emotion = CareMaxEmotion.ERROR)
                                        saveChatHistory(messages)
                                        tts?.speak(errorText, TextToSpeech.QUEUE_FLUSH, null, null)
                                    } finally {
                                        isLoading = false
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4FC3F7)),
                        shape = CircleShape,
                        modifier = Modifier.size(50.dp),
                        contentPadding = PaddingValues(0.dp),
                        enabled = !isLoading
                    ) {
                        Text("送信", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}