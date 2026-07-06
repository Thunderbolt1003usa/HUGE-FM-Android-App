package tech.linuxmc.hugefmapp

import android.content.ComponentName
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors

class MainActivity : ComponentActivity() {
    private var controllerFuture by mutableStateOf<ListenableFuture<MediaController>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            HUGEFMAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    RadioPlayerScreen(controllerFuture)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val sessionToken = SessionToken(this, ComponentName(this, RadioService::class.java))
        controllerFuture = MediaController.Builder(this, sessionToken).buildAsync()
    }

    override fun onStop() {
        super.onStop()
        controllerFuture?.let {
            MediaController.releaseFuture(it)
        }
        controllerFuture = null
    }
}

@Composable
fun RadioPlayerScreen(controllerFuture: ListenableFuture<MediaController>?) {
    var isPlaying by remember { mutableStateOf(false) }
    var currentSong by remember { mutableStateOf("HUGE FM Live") }
    var currentArtist by remember { mutableStateOf("Internet Radio") }
    var controller by remember { mutableStateOf<MediaController?>(null) }

    LaunchedEffect(controllerFuture) {
        if (controllerFuture == null) {
            controller = null
            isPlaying = false
            return@LaunchedEffect
        }
        controllerFuture.addListener({
            if (controllerFuture.isCancelled) return@addListener
            val c = try { controllerFuture.get() } catch (e: Exception) { null }
            if (c != null) {
                controller = c
                isPlaying = c.isPlaying
                
                c.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(playing: Boolean) {
                        isPlaying = playing
                    }

                    override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                        val title = mediaMetadata.title?.toString()
                        val artist = mediaMetadata.artist?.toString()
                        
                        if (!title.isNullOrEmpty() && title != "HUGE FM") {
                            if (title.contains(" - ")) {
                                val parts = title.split(" - ", limit = 2)
                                currentArtist = parts[0]
                                currentSong = parts[1]
                            } else {
                                currentSong = title
                                currentArtist = artist ?: "HUGE FM"
                            }
                        }
                    }
                })
                
                val meta = c.mediaMetadata
                val title = meta.title?.toString()
                val artist = meta.artist?.toString()
                if (!title.isNullOrEmpty() && title != "HUGE FM") {
                    if (title.contains(" - ")) {
                        val parts = title.split(" - ", limit = 2)
                        currentArtist = parts[0]
                        currentSong = parts[1]
                    } else {
                        currentSong = title
                        currentArtist = artist ?: "HUGE FM"
                    }
                }
            }
        }, MoreExecutors.directExecutor())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.background)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Reverted to the very first Radio Icon (Material) used inside the app
            Box(
                modifier = Modifier
                    .size(240.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Radio,
                    contentDescription = null,
                    modifier = Modifier.size(120.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Spacer(modifier = Modifier.height(48.dp))

            Text(
                text = currentSong,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                lineHeight = 34.sp,
                maxLines = 2
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = currentArtist,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(48.dp))

            Button(
                onClick = {
                    controller?.let {
                        if (it.isPlaying) it.pause() else it.play()
                    }
                },
                modifier = Modifier.size(88.dp),
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    modifier = Modifier.size(48.dp)
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = if (isPlaying) "LIVE" else "BEREIT",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (isPlaying) Color.Red else Color.Gray
            )
        }
    }
}

@Composable
fun HUGEFMAppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFFF44336),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFB71C1C),
            onPrimaryContainer = Color.White,
            secondary = Color(0xFFFFCDD2),
            background = Color(0xFF121212),
            surface = Color(0xFF1E1E1E),
            surfaceVariant = Color(0xFF333333)
        ),
        content = content
    )
}