package com.example.ui.studio

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.EmotionalTTSManager
import com.example.audio.EmotionalTTSManager.VoiceProfile
import com.example.data.api.ScriptScene
import com.example.data.model.ScriptProject
import com.example.viewmodel.AnimationStudioViewModel
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AnimationStudioScreen(
    viewModel: AnimationStudioViewModel,
    ttsManager: EmotionalTTSManager,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // State bindings
    val scriptInput by viewModel.scriptInput.collectAsStateWithLifecycle()
    val projectTitle by viewModel.projectTitle.collectAsStateWithLifecycle()
    val selectedVoice by viewModel.selectedVoice.collectAsStateWithLifecycle()
    
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val loadingStatus by viewModel.loadingStatus.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    
    val savedProjects by viewModel.savedProjects.collectAsStateWithLifecycle()
    val parsedScenes by viewModel.parsedScenes.collectAsStateWithLifecycle()
    val currentSceneIndex by viewModel.currentSceneIndex.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val textSpeakerProgress by viewModel.textSpeakerProgress.collectAsStateWithLifecycle()

    // Trigger Toast alerts on errors
    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = "ভয়েস ও এনিমেশন ক্রিয়েটর",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            fontFamily = FontFamily.SansSerif,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp)
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            
            // 1. CINEMATIC ANIMATED PLAYER (16:9 Aspect Ratio Canvas)
            item {
                Text(
                    text = "এনিমেশন ভিডিও প্রিভিউ",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .testTag("cinematic_player_card")
                        .shadow(12.dp, RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Black)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        
                        val activeScene = if (parsedScenes.isNotEmpty() && currentSceneIndex >= 0 && currentSceneIndex < parsedScenes.size) {
                            parsedScenes[currentSceneIndex]
                        } else {
                            null
                        }

                        if (activeScene != null) {
                            // Active animation renderer
                            StudioAnimationCanvas(
                                scene = activeScene,
                                isPlaying = isPlaying,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            // Empty State / Setup Instruction View
                            EmptyPlayerPlaceholder()
                        }

                        // Loading overlay
                        if (isLoading) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.7f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = loadingStatus,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 24.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. TIMELINE CONTROLS ROW
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Progress caption tracker
                        if (parsedScenes.isNotEmpty()) {
                            val activeIdx = currentSceneIndex.coerceIn(0, parsedScenes.size - 1)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "দৃশ্য ${activeIdx + 1} / ${parsedScenes.size}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "ইমোশন: ${parsedScenes[activeIdx].emotion.uppercase()}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            
                            LinearProgressIndicator(
                                progress = { (activeIdx + 1).toFloat() / parsedScenes.size },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                                    .clip(CircleShape),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.outlineVariant
                            )

                            // Scrolling caption text
                            Text(
                                text = "\"$textSpeakerProgress\"",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                minLines = 2
                            )
                        } else {
                            Text(
                                text = "কোনো এনিমেশন দৃশ্য এখনও লোড হয়নি",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Controls icons
                        Row(
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            IconButton(
                                onClick = { viewModel.skipPrevScene(ttsManager) },
                                enabled = parsedScenes.isNotEmpty() && currentSceneIndex > 0,
                                modifier = Modifier.testTag("control_prev")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowBack,
                                    contentDescription = "আগের দৃশ্য",
                                    tint = if (parsedScenes.isNotEmpty() && currentSceneIndex > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                            }

                            FilledIconButton(
                                onClick = {
                                    if (isPlaying) {
                                        viewModel.pausePlayback(ttsManager)
                                    } else {
                                        viewModel.startPlayback(ttsManager)
                                    }
                                },
                                enabled = parsedScenes.isNotEmpty(),
                                modifier = Modifier
                                    .size(54.dp)
                                    .testTag("control_play_pause"),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Close else Icons.Default.PlayArrow,
                                    contentDescription = "প্লে/পজ",
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            IconButton(
                                onClick = { viewModel.skipNextScene(ttsManager) },
                                enabled = parsedScenes.isNotEmpty() && currentSceneIndex + 1 < parsedScenes.size,
                                modifier = Modifier.testTag("control_next")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowForward,
                                    contentDescription = "পরের দৃশ্য",
                                    tint = if (parsedScenes.isNotEmpty() && currentSceneIndex + 1 < parsedScenes.size) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                }
            }

            // 3. VOICE NARRATOR SELECTION ROW
            item {
                Text(
                    text = "আকর্ষণীয় ভয়েস সিলেক্ট করুন (Smooth TTS Models)",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(VoiceProfile.values()) { profile ->
                        val isSelected = selectedVoice == profile
                        Card(
                            modifier = Modifier
                                .width(160.dp)
                                .clickable { viewModel.selectedVoice.value = profile }
                                .border(
                                    width = if (isSelected) 2.dp else 0.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                ),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = profile.displayName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "নির্বাচিত",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = profile.langName,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = profile.descBng,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    maxLines = 2,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }
                }
            }

            // 4. INSTANT STORY SCRIPT TEMPLATES
            item {
                Text(
                    text = "তাত্ক্ষণিক ডেমো স্ক্রিপ্ট সিলেক্ট করুন",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(viewModel.scriptTemplates) { template ->
                        SuggestionChip(
                            label = { Text(text = template.title) },
                            onClick = { viewModel.applyTemplate(template) },
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }

            // 5. SCREENPLAY WORKSTATION (Title & Screenplay Input)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "স্ক্রিপ্ট এডিটর",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        OutlinedTextField(
                            value = projectTitle,
                            onValueChange = { viewModel.projectTitle.value = it },
                            label = { Text("ভিডিওর শিরোনাম (প্রজেক্ট নাম)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("project_title_input"),
                            leadingIcon = { Icon(imageVector = Icons.Default.Edit, contentDescription = null) }
                        )

                        OutlinedTextField(
                            value = scriptInput,
                            onValueChange = { viewModel.scriptInput.value = it },
                            placeholder = { Text("এখানে আপনার সম্পূর্ণ স্ক্রিপ্টটি লিখুন (বাংলা অথবা ইংরেজিতে)... যত বড় স্ক্রিপ্ট দিবেন এনিমেশন ঠিক ততটাই বড় তৈরি হবে।") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .testTag("script_input_text"),
                            maxLines = 8,
                            leadingIcon = { 
                                Icon(
                                    imageVector = Icons.Default.Edit, 
                                    contentDescription = null
                                ) 
                            }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { 
                                    viewModel.scriptInput.value = ""
                                    viewModel.projectTitle.value = ""
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("মুছে ফেলুন")
                                }
                            }

                            Button(
                                onClick = { 
                                    viewModel.compileAnimationFromScript(ttsManager)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(2f)
                                    .testTag("generate_animation_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Star, 
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("এনিমেশন তৈরি করুন")
                                }
                            }
                        }
                    }
                }
            }

            // 6. CREATOR HISTORICAL ARCHIVES (Room SQLite History Library)
            if (savedProjects.isNotEmpty()) {
                item {
                    Text(
                        text = "পূর্ববর্তী প্রজেক্ট গ্যালারি",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    savedProjects.forEach { project ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { viewModel.loadProject(project) }
                                ) {
                                    Text(
                                        text = project.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = project.rawScript,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { viewModel.loadProject(project) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = "লোড ও প্লে",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    IconButton(
                                        onClick = { viewModel.deleteProject(project.id) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "মুছে ফেলুন",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- PLACEHOLDER RENDERER ON EMPTY TIMELINE ---

@Composable
fun EmptyPlayerPlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0F2027),
                        Color(0xFF203A43),
                        Color(0xFF2C5364)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.5f),
                modifier = Modifier
                    .size(56.dp)
                    .animateContentSize()
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "কোনো এনিমেশন ভিডিও তৈরি নেই",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "নিচে স্ক্রিপ্ট লিখে ‘এনিমেশন তৈরি করুন’ চাপুন। এআই তাত্ক্ষণিকভাবে ইমোশন ট্র্যাক করে মাখনের মতো ভয়েস সিলেক্ট করবে এবং মিল রেখে এনিমেশন তৈরি করবে!",
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                lineHeight = 15.sp
            )
        }
    }
}

// --- PROFESSIONAL CUSTOM-DRAWS VECTOR CANVAS ANIMATORS ---

@Composable
fun StudioAnimationCanvas(
    scene: ScriptScene,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    // 1. Infinite scaling/rotatory states to populate active visuals
    val infiniteTransition = rememberInfiniteTransition(label = "studio_canvas")

    val parallaxDelta by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 25000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bg_rot"
    )

    val bounceMouth by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lip_sync"
    )

    val blinkState by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3000
                0.0f at 0
                0.0f at 2800
                1.0f at 2900 // sudden blink blink
                0.0f at 3000
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "eyes_blink"
    )

    val windPulse by infiniteTransition.animateFloat(
        initialValue = -50f,
        targetValue = 50f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = SineWaveEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wind"
    )

    // Dynamic wave visualizer bars pulse state
    val barPulse1 by infiniteTransition.animateFloat(initialValue = 0.1f, targetValue = 0.9f, animationSpec = infiniteRepeatable(tween(durationMillis = 200, easing = FastOutLinearInEasing), RepeatMode.Reverse), label = "v1")
    val barPulse2 by infiniteTransition.animateFloat(initialValue = 0.2f, targetValue = 0.75f, animationSpec = infiniteRepeatable(tween(durationMillis = 250, easing = LinearOutSlowInEasing), RepeatMode.Reverse), label = "v2")
    val barPulse3 by infiniteTransition.animateFloat(initialValue = 0.05f, targetValue = 0.85f, animationSpec = infiniteRepeatable(tween(durationMillis = 180, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "v3")

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        // -- DRAW BACKDROP ACCORDING TO SPECIFIED THEME STYLE --
        when (scene.themeStyle.lowercase()) {
            "space" -> {
                // Purple interstellar depth
                val bgBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFF03001E), Color(0xFF7303C0), Color(0xFFEC38BC))
                )
                drawRect(bgBrush)

                // Render dynamic traveling stars
                val angleRad = Math.toRadians(parallaxDelta.toDouble())
                for (i in 1..25) {
                    val starX = (width / 2 + cos(angleRad + i * 15) * (150 + i * 12)).toFloat() % width
                    val starY = (height / 2 + sin(angleRad + i * 15) * (100 + i * 8)).toFloat() % height
                    drawCircle(
                        color = Color.White.copy(alpha = 0.6f + (i % 4) * 0.1f),
                        radius = 2.dp.toPx() + (i % 3),
                        center = Offset(starX, starY)
                    )
                }

                // Central glowing nebula circle
                drawCircle(
                    color = Color(0xFF00F2FE).copy(alpha = 0.15f),
                    radius = 90.dp.toPx(),
                    center = Offset(width * 0.3f, height * 0.4f)
                )
            }
            "nature" -> {
                // Warm sunny sky gradient
                val skyBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFF2980B9), Color(0xFF6DD5FA), Color(0xFFFFFFFF))
                )
                drawRect(skyBrush)

                // Sunny rays
                drawCircle(
                    color = Color(0xFFF1C40F).copy(alpha = 0.35f),
                    radius = 120.dp.toPx(),
                    center = Offset(width, 0f)
                )

                // Scenic hills path (back layer)
                val backHillPath = Path().apply {
                    moveTo(0f, height)
                    quadraticTo(width * 0.4f, height * 0.55f, width * 0.8f, height)
                    lineTo(width, height)
                    lineTo(0f, height)
                }
                drawPath(backHillPath, Color(0xFF27AE60).copy(alpha = 0.7f))

                // Scenic hills path (front layer)
                val frontHillPath = Path().apply {
                    moveTo(0f, height)
                    quadraticTo(width * 0.2f, height * 0.75f, width * 0.6f, height * 0.68f)
                    quadraticTo(width * 0.9f, height * 0.62f, width, height)
                    lineTo(width, height)
                    lineTo(0f, height)
                }
                drawPath(frontHillPath, Color(0xFF2ECC71))

                // Nature dynamic winds blowing particles
                for (j in 1..4) {
                    val windY = height * 0.3f + (j * 35).dp.toPx()
                    val windX = ((parallaxDelta * 4f + j * 200f) % (width + 100)) - 50
                    drawLine(
                        color = Color.White.copy(alpha = 0.4f),
                        start = Offset(windX, windY),
                        end = Offset(windX + 60.dp.toPx(), windY),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            "nature_dark" -> {
                // Mystique night skyline
                val nightSky = Brush.linearGradient(
                    colors = listOf(Color(0xFF0F2027), Color(0xFF203A43), Color(0xFF2C5364))
                )
                drawRect(nightSky)

                // Celestial full moon with circular glow
                drawCircle(
                    color = Color(0xFFECEFF1).copy(alpha = 0.3f),
                    radius = 45.dp.toPx(),
                    center = Offset(width * 0.8f, height * 0.25f)
                )
                drawCircle(
                    color = Color(0xFFF1F1F1),
                    radius = 35.dp.toPx(),
                    center = Offset(width * 0.8f, height * 0.25f)
                )

                // Forest silhouettes
                val forestPath = Path().apply {
                    moveTo(0f, height)
                    lineTo(0f, height * 0.78f)
                    for (k in 0..15) {
                        val treeX = k * (width / 15)
                        val treePeak = height * 0.70f + (k % 3) * 15.dp.toPx()
                        lineTo(treeX, treePeak)
                        lineTo(treeX + 15.dp.toPx(), height * 0.76f)
                    }
                    lineTo(width, height * 0.78f)
                    lineTo(width, height)
                    close()
                }
                drawPath(forestPath, Color(0xFF111D12))

                // Falling shining stars
                val startX = (parallaxDelta * 3f) % (width + 300) - 200
                val startY = (parallaxDelta * 1.5f) % (height + 150) - 100
                drawLine(
                    color = Color(0xFF81D4FA),
                    start = Offset(startX, startY),
                    end = Offset(startX + 30.dp.toPx(), startY + 15.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            "tech" -> {
                // Charcoal cybernetic dashboard
                val matrixBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFF000000), Color(0xFF0F2027))
                )
                drawRect(matrixBrush)

                // Neon network grids drawing on background
                val gridYOffset = parallaxDelta % 40.dp.toPx()
                for (y in 0..5) {
                    val lineY = y * 40.dp.toPx() + gridYOffset
                    drawLine(
                        color = Color(0xFF00FFCC).copy(alpha = 0.15f),
                        start = Offset(0f, lineY),
                        end = Offset(width, lineY),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Grid nodes and pulsing circle concentric
                drawCircle(
                    color = Color(0xFF00FFCC).copy(alpha = 0.12f),
                    radius = (100.dp.toPx() + (parallaxDelta % 30.dp.toPx())),
                    center = Offset(width / 2, height / 2)
                )
            }
            "history" -> {
                // Imperial royal library feel
                val royalBg = Brush.radialGradient(
                    colors = listOf(Color(0xFF8E1537), Color(0xFF2C041C)),
                    center = Offset(width / 2, height / 2)
                )
                drawRect(royalBg)

                // Column architecture borders
                drawRoundRect(
                    color = Color(0xFFD4AF37).copy(alpha = 0.2f),
                    topLeft = Offset(12.dp.toPx(), 12.dp.toPx()),
                    size = Size(width - 24.dp.toPx(), height - 24.dp.toPx()),
                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }
            else -> {
                // "abstract" or default palette
                val abstractBg = Brush.sweepGradient(
                    colors = listOf(Color(0xFFD00070), Color(0xFFE25B00), Color(0xFFD00070)),
                    center = Offset(width / 2, height / 2)
                )
                drawRect(abstractBg)

                // Fluid floating glowing particles
                for (a in 1..8) {
                    val bubbleRadius = 25.dp.toPx() + (a % 3) * 10f
                    val bubbleCenter = Offset(
                        x = (width * 0.12f * a + windPulse * (a % 3)) % width,
                        y = (height * 0.85f - a * 20.dp.toPx()) % height
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.15f),
                        radius = bubbleRadius,
                        center = bubbleCenter
                    )
                }
            }
        }

        // -- DRAW AVATAR (THE NARRATOR CARTOON CHARACTER) PROCEDURALLY --
        val avatarCenterX = width * 0.75f
        val avatarCenterY = height * 0.58f

        // 1. Shadow halo behind character
        drawCircle(
            color = Color.Black.copy(alpha = 0.25f),
            radius = 55.dp.toPx(),
            center = Offset(avatarCenterX, avatarCenterY)
        )

        // 2. Character Torso/Shoulders
        val torsoPath = Path().apply {
            moveTo(avatarCenterX - 45.dp.toPx(), height)
            quadraticTo(
                avatarCenterX - 35.dp.toPx(), avatarCenterY + 30.dp.toPx(),
                avatarCenterX - 15.dp.toPx(), avatarCenterY + 25.dp.toPx()
            )
            lineTo(avatarCenterX + 15.dp.toPx(), avatarCenterY + 25.dp.toPx())
            quadraticTo(
                avatarCenterX + 35.dp.toPx(), avatarCenterY + 30.dp.toPx(),
                avatarCenterX + 45.dp.toPx(), height
            )
            close()
        }
        drawPath(torsoPath, Color(0xFF1E3C72)) // Dark navy suit/shirt

        // 3. Neck
        val neckSize = Size(14.dp.toPx(), 16.dp.toPx())
        drawRect(
            color = Color(0xFFFFD4B2), // Skin tone light peach
            topLeft = Offset(avatarCenterX - 7.dp.toPx(), avatarCenterY + 12.dp.toPx()),
            size = neckSize
        )

        // 4. Face/Head
        drawCircle(
            color = Color(0xFFFFD4B2),
            radius = 24.dp.toPx(),
            center = Offset(avatarCenterX, avatarCenterY)
        )

        // 5. Hair (Procedural depending on character selection/expression)
        val hairPath = Path().apply {
            moveTo(avatarCenterX - 26.dp.toPx(), avatarCenterY - 6.dp.toPx())
            cubicTo(
                avatarCenterX - 24.dp.toPx(), avatarCenterY - 26.dp.toPx(),
                avatarCenterX - 6.dp.toPx(), avatarCenterY - 32.dp.toPx(),
                avatarCenterX, avatarCenterY - 28.dp.toPx()
            )
            cubicTo(
                avatarCenterX + 12.dp.toPx(), avatarCenterY - 32.dp.toPx(),
                avatarCenterX + 25.dp.toPx(), avatarCenterY - 24.dp.toPx(),
                avatarCenterX + 26.dp.toPx(), avatarCenterY - 6.dp.toPx()
            )
            lineTo(avatarCenterX + 22.dp.toPx(), avatarCenterY - 18.dp.toPx())
            lineTo(avatarCenterX - 22.dp.toPx(), avatarCenterY - 18.dp.toPx())
            close()
        }
        drawPath(hairPath, Color(0xFF2C3E50)) // Stylish dark hair

        // 6. Eyes
        val leftEyeCenterY = avatarCenterY - 4.dp.toPx()
        val rightEyeCenterY = avatarCenterY - 4.dp.toPx()
        val leftEyeCenterX = avatarCenterX - 9.dp.toPx()
        val rightEyeCenterX = avatarCenterX + 9.dp.toPx()

        if (blinkState > 0.85f) {
            // Blinking closed eye line
            drawLine(
                color = Color(0xFF333333),
                start = Offset(leftEyeCenterX - 3.dp.toPx(), leftEyeCenterY),
                end = Offset(leftEyeCenterX + 3.dp.toPx(), leftEyeCenterY),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF333333),
                start = Offset(rightEyeCenterX - 3.dp.toPx(), rightEyeCenterY),
                end = Offset(rightEyeCenterX + 3.dp.toPx(), rightEyeCenterY),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        } else {
            // Open pupil
            val normalEyeRadius = 3.dp.toPx()
            val excitedEyeRadius = 4.dp.toPx()
            val isExcited = scene.avatarExpression == "talking_excited"
            
            drawCircle(
                color = Color.White,
                radius = if (isExcited) excitedEyeRadius else normalEyeRadius,
                center = Offset(leftEyeCenterX, leftEyeCenterY)
            )
            drawCircle(
                color = Color.White,
                radius = if (isExcited) excitedEyeRadius else normalEyeRadius,
                center = Offset(rightEyeCenterX, rightEyeCenterY)
            )

            // Inner iris pupil black dot
            drawCircle(
                color = Color(0xFF111111),
                radius = 1.3f.dp.toPx(),
                center = Offset(leftEyeCenterX, leftEyeCenterY)
            )
            drawCircle(
                color = Color(0xFF111111),
                radius = 1.3f.dp.toPx(),
                center = Offset(rightEyeCenterX, rightEyeCenterY)
            )
        }

        // 7. Eyebrows (Dynamic tilt based on emotion)
        val eyeInX = 3.dp.toPx()

        when (scene.avatarExpression) {
            "talking_excited" -> {
                // High curved eyebrows
                drawLine(
                    color = Color(0xFF2C3E50),
                    start = Offset(leftEyeCenterX - eyeInX - 1.dp.toPx(), leftEyeCenterY - 8.dp.toPx()),
                    end = Offset(leftEyeCenterX + eyeInX, leftEyeCenterY - 10.dp.toPx()),
                    strokeWidth = 1.8f.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFF2C3E50),
                    start = Offset(rightEyeCenterX - eyeInX, rightEyeCenterY - 10.dp.toPx()),
                    end = Offset(rightEyeCenterX + eyeInX + 1.dp.toPx(), rightEyeCenterY - 8.dp.toPx()),
                    strokeWidth = 1.8f.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            "talking_sad" -> {
                // Sad angled eyebrows (tilted upwards in the center)
                drawLine(
                    color = Color(0xFF2C3E50),
                    start = Offset(leftEyeCenterX - eyeInX, leftEyeCenterY - 6.dp.toPx()),
                    end = Offset(leftEyeCenterX + eyeInX, leftEyeCenterY - 9.dp.toPx()),
                    strokeWidth = 1.8f.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFF2C3E50),
                    start = Offset(rightEyeCenterX - eyeInX, rightEyeCenterY - 9.dp.toPx()),
                    end = Offset(rightEyeCenterX + eyeInX, rightEyeCenterY - 6.dp.toPx()),
                    strokeWidth = 1.8f.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            "talking_serious" -> {
                // Stern straight eyebrows
                drawLine(
                    color = Color(0xFF2C3E50),
                    start = Offset(leftEyeCenterX - eyeInX, leftEyeCenterY - 8.dp.toPx()),
                    end = Offset(leftEyeCenterX + eyeInX, leftEyeCenterY - 8.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFF2C3E50),
                    start = Offset(rightEyeCenterX - eyeInX, rightEyeCenterY - 8.dp.toPx()),
                    end = Offset(rightEyeCenterX + eyeInX, rightEyeCenterY - 8.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            else -> {
                // "talking_happy" & normal general curved rest Brows
                drawLine(
                    color = Color(0xFF2C3E50),
                    start = Offset(leftEyeCenterX - eyeInX, leftEyeCenterY - 7.dp.toPx()),
                    end = Offset(leftEyeCenterX + eyeInX, leftEyeCenterY - 8.dp.toPx()),
                    strokeWidth = 1.8f.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFF2C3E50),
                    start = Offset(rightEyeCenterX - eyeInX, rightEyeCenterY - 8.dp.toPx()),
                    end = Offset(rightEyeCenterX + eyeInX, rightEyeCenterY - 7.dp.toPx()),
                    strokeWidth = 1.8f.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // 8. Lip-Synced Character Mouth (LOOPS WHEN PLAYING)
        val mouthY = avatarCenterY + 7.dp.toPx()
        if (isPlaying) {
            val mouthHeightScale = bounceMouth // dynamic scale floating
            val maxMouthRad = 4.dp.toPx()
            
            // Draw open speech oval
            drawRoundRect(
                color = Color(0xFFE74C3C),
                topLeft = Offset(avatarCenterX - 3.5f.dp.toPx(), mouthY - (mouthHeightScale * maxMouthRad)),
                size = Size(7.dp.toPx(), 2.5f.dp.toPx() + (mouthHeightScale * maxMouthRad * 2)),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
        } else {
            // Static friendly smiling curve mouth when paused
            val smilePath = Path().apply {
                moveTo(avatarCenterX - 4.dp.toPx(), mouthY)
                quadraticTo(avatarCenterX, mouthY + 3.dp.toPx(), avatarCenterX + 4.dp.toPx(), mouthY)
            }
            drawPath(
                path = smilePath,
                color = Color(0xFF4A4A4A),
                style = Stroke(width = 1.8f.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // -- AUDIO REACTIVE NEON WAVEFORM ON THE LEFT CORNER --
        val visBaseY = height - 16.dp.toPx()
        val visStartX = 18.dp.toPx()
        val spacing = 5.dp.toPx()
        val maxVisHeight = 35.dp.toPx()

        if (isPlaying) {
            val h1 = maxVisHeight * barPulse1
            val h2 = maxVisHeight * barPulse2
            val h3 = maxVisHeight * barPulse3

            drawRect(color = Color(0xFF00FFCC), topLeft = Offset(visStartX, visBaseY - h1), size = Size(3.dp.toPx(), h1))
            drawRect(color = Color(0xFF00EDFF), topLeft = Offset(visStartX + spacing, visBaseY - h2), size = Size(3.dp.toPx(), h2))
            drawRect(color = Color(0xFFE040FB), topLeft = Offset(visStartX + spacing * 2, visBaseY - h3), size = Size(3.dp.toPx(), h3))
            drawRect(color = Color(0xFF00FFCC), topLeft = Offset(visStartX + spacing * 3, visBaseY - h1 * 0.7f), size = Size(3.dp.toPx(), h1 * 0.7f))
        } else {
            // Draw flat idling nodes
            drawCircle(color = Color.White.copy(alpha = 0.5f), radius = 2.dp.toPx(), center = Offset(visStartX, visBaseY))
            drawCircle(color = Color.White.copy(alpha = 0.5f), radius = 2.dp.toPx(), center = Offset(visStartX + spacing, visBaseY))
            drawCircle(color = Color.White.copy(alpha = 0.5f), radius = 2.dp.toPx(), center = Offset(visStartX + spacing * 2, visBaseY))
        }
    }
    
    // We render captions using overlay Jetpack HTML Text on top of the Canvas in our outer Box
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 12.dp, start = 12.dp, end = 12.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color.Black.copy(alpha = 0.65f),
            modifier = Modifier.padding(horizontal = 14.dp)
        ) {
            Text(
                text = scene.text,
                color = Color.White,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

// Sine curve easing configuration helper
val SineWaveEasing = Easing { fraction ->
    sin(fraction * Math.PI).toFloat()
}
