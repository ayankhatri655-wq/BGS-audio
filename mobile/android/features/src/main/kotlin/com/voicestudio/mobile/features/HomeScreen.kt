package com.voicestudio.mobile.features

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.voicestudio.mobile.designsystem.*

private data class HomeDestination(val route: String, val title: String, val detail: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector, val primary: Boolean = false)

private val primaryDestinations = listOf(
    HomeDestination("speak", "mobile.tabs.speak", "mobile.speak.placeholder", VSIcons.Wave, true),
    HomeDestination("voices", "nav.clone", "clone.reference_hint", Icons.Default.Person, true),
    HomeDestination("dub", "nav.dub", "homeUi.dub", VSIcons.Video, true),
    HomeDestination("dictate", "nav.dictation", "mobile.dictate.tap_to_start", VSIcons.Mic, true),
)

private val createDestinations = listOf(
    HomeDestination("design", "nav.design", "clone.design_placeholder", Icons.Default.Create),
    HomeDestination("stories", "nav.stories", "stories.subtitle", Icons.Default.Person),
    HomeDestination("audiobook", "audiobook.title", "audiobook.subtitle", VSIcons.Folder),
    HomeDestination("batch", "batch.title", "mobile.dub.pick_media", Icons.AutoMirrored.Filled.List),
    HomeDestination("workflows", "workflows.title", "workflows.heading", Icons.Default.Share),
    HomeDestination("gallery", "nav.gallery", "clone.preview_voice", Icons.Default.Person),
)

private val toolDestinations = listOf(
    HomeDestination("models", "mobile.local.models", "mobile.local.installed", VSIcons.Download),
    HomeDestination("connect", "mobile.local.my_computer", "mobile.local.pair_settings", VSIcons.Computer),
    HomeDestination("transcriptions", "transcriptions.title", "mobile.transcripts.hint", Icons.AutoMirrored.Filled.List),
    HomeDestination("handoff", "mobile.handoff.title", "mobile.handoff.hint", VSIcons.Folder),
    HomeDestination("calls", "calls.title", "mobile.calls.hint", Icons.Default.Call),
    HomeDestination("local-api", "mobile.host.title", "mobile.host.hint", Icons.Default.Settings),
    HomeDestination("tools", "tools.title", "compare.title", Icons.Default.Settings),
)

@Composable fun HomeScreen(vm: StudioViewModel, navigate: (String)->Unit) {
    val phone by vm.phone.state.collectAsState()
    val host by vm.state.collectAsState()
    var audioSource by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        val failure=vm.failureHandler()
        try { vm.phone.refresh() } catch(e: kotlinx.coroutines.CancellationException) {throw e} catch(e: Exception) {failure(e)}
    }
    Screen {
        Column(Modifier.widthIn(max=900.dp).fillMaxWidth().align(Alignment.CenterHorizontally), verticalArrangement=Arrangement.spacedBy(16.dp)) {
            if(!LocalScreenTitleProvided.current) Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
                Text(tr("app.name"), Modifier.weight(1f).semantics { heading() }, style=MaterialTheme.typography.titleMedium)
                TextButton(onClick={navigate("projects")}) { Icon(VSIcons.Folder,null); Text(tr("projects.title")) }
            }
            StudioBanner(onSpeak={navigate("speak")}, onClone={navigate("clone")})
            BoxWithConstraints {
                val columns = if(maxWidth >= 326.dp * LocalDensity.current.fontScale) 2 else 1
                val primaryRows = remember(columns) { primaryDestinations.chunked(columns) }
                val createRows = remember(columns) { createDestinations.chunked(columns) }
                Column(verticalArrangement=Arrangement.spacedBy(14.dp)) {
                    Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
                        primaryRows.forEach { group ->
                            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                                group.forEach { item -> StudioFeatureCard(item,Modifier.weight(1f)) {navigate(if(item.route=="voices") "clone" else item.route)} }
                            }
                        }
                    }
                    Heading("nav.design")
                    Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
                        createRows.forEach { group ->
                            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                                group.forEach { item -> StudioFeatureCard(item,Modifier.weight(1f)) {navigate(item.route)} }
                            }
                        }
                    }
                }
            }
            HomeSection("tools.title") {
                toolDestinations.forEach { item ->
                    HomeRow(tr(item.title), tr(item.detail), item.icon, Modifier.testTag("home.${item.route}")) {
                        navigate(item.route)
                    }
                }
            }
            HomeSection("projects.generated_audio") {
                if(phone.recent.isEmpty()&&host.history.isEmpty()) HomeEmpty("mobile.speak.empty_recent")
                phone.recent.take(4).forEach { item ->
                    HomeRow(item.text,tr("mobile.local.this_phone"),Icons.Default.PlayArrow,Modifier.testTag("home.audio.${item.id}")) {
                        audioSource="phone";vm.phone.play(item)
                    }
                }
                host.history.take(4).forEach {item ->
                    HomeRow(item.text,tr("mobile.local.my_computer"),Icons.Default.PlayArrow) {
                        vm.api?.let {audioSource="computer";vm.play(it.audioPath(item.audioPath))}
                    }
                }
                if(audioSource=="phone") phone.audio?.let {LocalAudioPlayer(it,vm::failureHandler)}
                if(audioSource=="computer") vm.api?.let {api -> host.audio?.let {HostPlayer(api,it,vm::failureHandler)} }
            }
            HomeSection("projects.title") {
                if(phone.dubs.isEmpty()&&host.dubHistory.isEmpty()) HomeEmpty("projects.empty")
                phone.dubs.take(4).forEach { record ->
                    HomeRow(record.request.title,tr(if(record.checkpoint.done) "mobile.local.this_phone" else record.checkpoint.stage),VSIcons.Video,Modifier.testTag("home.project.${record.request.id}")) {
                        navigate("project/${record.request.id}")
                    }
                }
                if(host.dubHistory.isNotEmpty()) HomeRow(tr("mobile.dub.history"),tr("mobile.local.my_computer"),VSIcons.Computer) {navigate("host-dubs")}
            }
            HomeSection("clone.saved_profiles") {
                if(phone.voices.isEmpty()&&host.profiles.isEmpty()) HomeEmpty("mobile.simple.empty_voices")
                phone.voices.take(4).forEach {voice ->
                    HomeRow(voice.name,tr("mobile.local.this_phone"),Icons.Default.Person) {
                        vm.preference {it.copy(runLocations=it.runLocations+("speak" to "phone"))}
                        navigate("voice/${voice.id}")
                    }
                }
                host.profiles.take(4).forEach {voice -> HomeRow(voice.name,tr("mobile.local.my_computer"),Icons.Default.Person) {
                    vm.preference {it.copy(runLocations=it.runLocations+("speak" to "computer"))}
                    navigate("host-voice/"+android.net.Uri.encode(voice.id))
                } }
            }
        }
    }
}

@Composable private fun StudioBanner(onSpeak: () -> Unit, onClone: () -> Unit) {
    val gradient = Brush.linearGradient(listOf(role("surfaceRaised"), role("messageSurface")))
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = role("surfaceRaised"),
        border = BorderStroke(VSTheme.borderWidth, role("border")),
        modifier = Modifier.fillMaxWidth().testTag("home.hero")
    ) {
        Column(
            Modifier.background(gradient).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.testTag("home.hero-text"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(tr("app.name"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
                Text(tr("mobile.home.subtitle"), style = MaterialTheme.typography.bodyMedium, color = role("textMuted"))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onSpeak,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = role("messageAction"), contentColor = role("messageActionForeground"))
                ) {
                    Icon(VSIcons.Wave, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("mobile.tabs.speak"), fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onClone,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(VSTheme.borderWidth, role("border")),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = role("surface"), contentColor = role("text"))
                ) {
                    Icon(Icons.Default.Person, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("nav.clone"))
                }
            }
        }
    }
}

@Composable private fun StudioFeatureCard(item: HomeDestination, modifier: Modifier, click: ()->Unit) {
    val interaction=remember {MutableInteractionSource()}
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if(pressed) 0.97f else 1f,spring(stiffness=Spring.StiffnessMedium),label="cardScale")
    Surface(
        onClick=click,
        interactionSource=interaction,
        modifier=modifier.testTag("home.${item.route}").graphicsLayer {scaleX=scale;scaleY=scale},
        shape=RoundedCornerShape(18.dp),
        color=role(if(item.primary) "surfaceRaised" else "surface"),
        border=BorderStroke(VSTheme.borderWidth,role("border"))
    ) {
        Column(Modifier.heightIn(min=if(item.primary) 118.dp else 104.dp).padding(14.dp),verticalArrangement=Arrangement.SpaceBetween) {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                Surface(shape=RoundedCornerShape(12.dp),color=role("messageSurface")) {
                    Icon(item.icon,null,Modifier.size(36.dp).padding(8.dp),tint=role("messageAction"))
                }
                Icon(Icons.AutoMirrored.Filled.ArrowForward,null,tint=role("textMuted"),modifier=Modifier.size(16.dp))
            }
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Text(tr(item.title),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
                Text(tr(item.detail),style=MaterialTheme.typography.bodySmall,color=role("textMuted"),
                    maxLines=if(LocalDensity.current.fontScale>1.3f) Int.MAX_VALUE else 2,overflow=TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable private fun HomeSection(title: String, content: @Composable ColumnScope.()->Unit) {
    Column(verticalArrangement=Arrangement.spacedBy(VSTheme.gap)) {
        Heading(title)
        Surface(Modifier.fillMaxWidth().animateContentSize(spring(stiffness=Spring.StiffnessMediumLow)),shape=RoundedCornerShape(18.dp),color=role("surface"),border=BorderStroke(VSTheme.borderWidth,role("border"))) {
            Column(Modifier.padding(VSTheme.inset),verticalArrangement=Arrangement.spacedBy(VSTheme.gap),content=content)
        }
    }
}

@Composable private fun HomeEmpty(key: String) {Text(tr(key),Modifier.padding(vertical=VSTheme.gap),color=role("textMuted"))}

@Composable private fun HomeRow(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier=Modifier, click: ()->Unit) {
    Surface(onClick=click,modifier=modifier.fillMaxWidth(),color=role("surface"),shape=RoundedCornerShape(12.dp)) {
        Row(Modifier.heightIn(min=48.dp).padding(vertical=4.dp),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically) {
            Surface(shape=RoundedCornerShape(10.dp),color=role("messageSurface"),modifier=Modifier.size(36.dp)) {
                Box(contentAlignment=Alignment.Center) {Icon(icon,null,Modifier.size(20.dp),tint=role("messageAction"))}
            }
            Column(Modifier.weight(1f)) {
                Text(title,fontWeight=FontWeight.Medium,maxLines=2,overflow=TextOverflow.Ellipsis)
                Text(subtitle,style=MaterialTheme.typography.bodySmall,color=role("textMuted"),maxLines=1,overflow=TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward,null,Modifier.size(18.dp),tint=role("textMuted"))
        }
    }
}

@Composable fun HomeHero(modifier: Modifier = Modifier) {
    Column(modifier.testTag("home.hero-text"),verticalArrangement=Arrangement.spacedBy(6.dp)) {
        Text(tr("app.name"),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,
            modifier=Modifier.semantics {heading()})
        Text(tr("mobile.home.subtitle"),style=MaterialTheme.typography.bodyMedium,color=role("textMuted"))
    }
}
