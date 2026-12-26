package com.voicestudio.mobile

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.voicestudio.mobile.designsystem.*
import com.voicestudio.mobile.features.*

private val tabs=listOf("home","voices","dub","dictate","settings")
internal fun isWorkspace(route:String)=route in tabs

@Composable internal fun StudioTopBar(route:String,onBack:()->Unit,onProjects:()->Unit,languagePicker:@Composable ()->Unit) {
    val title=when {
        route=="home" -> "app.name"
        route=="transcriptions" -> "transcriptions.title"
        route=="handoff" -> "mobile.handoff.title"
        route=="design"||route.startsWith("community-design/") -> "nav.design"
        route=="stories" -> "nav.stories"
        route=="audiobook" -> "audiobook.title"
        route=="batch" -> "batch.title"
        route=="gallery" -> "nav.gallery"
        route=="workflows" -> "workflows.title"
        route=="calls" -> "calls.title"
        route=="local-api" -> "mobile.host.title"
        route=="tools" -> "tools.title"
        route=="incoming" -> "mobile.integration.received"
        route.startsWith("preset/") -> "mobile.tabs.speak"
        route=="models" -> "mobile.local.models"
        route=="donate" -> "mobile.support.donate"
        route=="pro" -> "proPage.title"
        route=="other-apps" -> "mobile.support.other_apps"
        route=="projects"||route.startsWith("project/") -> "projects.title"
        route=="host-dubs" -> "mobile.dub.history"
        route=="speak"||route.startsWith("voice/")||route.startsWith("host-voice/") -> "mobile.tabs.speak"
        route=="clone" -> "mobile.voices.new_clone"
        else -> "mobile.tabs.$route"
    }
    Surface(color=role("toolbar"),border=BorderStroke(VSTheme.borderWidth,role("toolbarBorder"))) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().heightIn(min=56.dp).padding(horizontal=VSTheme.inset,vertical=4.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            if(!isWorkspace(route)) IconButton(onClick=onBack) {Icon(Icons.AutoMirrored.Filled.ArrowBack,tr("common.back"))}
            else if(route=="home") {
                Surface(shape=RoundedCornerShape(10.dp),color=role("messageSurface"),modifier=Modifier.size(32.dp)) {
                    Box(contentAlignment=Alignment.Center) {Icon(VSIcons.Wave,null,Modifier.size(18.dp),tint=role("messageAction"))}
                }
            }
            Text(tr(title),Modifier.weight(1f).semantics {heading()},style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)
            languagePicker()
            if(route=="home") Surface(onClick=onProjects,shape=RoundedCornerShape(12.dp),color=role("toolbarControl"),border=BorderStroke(VSTheme.borderWidth,role("border"))) {
                Row(Modifier.padding(horizontal=10.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    Icon(VSIcons.Folder,null,Modifier.size(18.dp),tint=role("messageAction"))
                    Text(tr("projects.title"), Modifier.widthIn(max=104.dp), style=MaterialTheme.typography.labelMedium, maxLines=1, overflow=TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** Full-width docked studio navigation bar with top active indicator and rounded-square badges. */
@Composable internal fun StudioDock(workspace:String,navigate:(String)->Unit) {
    val haptic=LocalHapticFeedback.current
    Surface(color=role("toolbar"),border=BorderStroke(VSTheme.borderWidth,role("toolbarBorder")),modifier=Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().navigationBarsPadding().selectableGroup().padding(horizontal=8.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically) {
            tabs.forEach {tab ->
                val label=tr(if(tab=="home") "nav.home" else "mobile.tabs.$tab")
                val selected=workspace==tab
                val pillColor by animateColorAsState(if(selected) role("messageSurface") else androidx.compose.ui.graphics.Color.Transparent,tween(200),label="dockPill")
                val contentColor by animateColorAsState(role(if(selected) "messageAction" else "textMuted"),tween(200),label="dockTint")
                val indicatorColor by animateColorAsState(if(selected) role("messageAction") else androidx.compose.ui.graphics.Color.Transparent,tween(200),label="dockIndicator")
                val iconScale by animateFloatAsState(if(selected) 1.08f else 1f,spring(dampingRatio=Spring.DampingRatioMediumBouncy,stiffness=Spring.StiffnessMedium),label="dockScale")
                Column(Modifier.weight(1f).heightIn(min=58.dp).clip(RoundedCornerShape(14.dp)).selectable(selected=selected,role=Role.Tab,onClick={haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove);navigate(tab)})
                    .semantics {contentDescription=label},horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(3.dp,Alignment.CenterVertically)) {
                    Box(Modifier.width(24.dp).height(3.dp).background(indicatorColor,RoundedCornerShape(2.dp)))
                    Box(Modifier.size(46.dp,34.dp).background(pillColor,RoundedCornerShape(11.dp)),contentAlignment=Alignment.Center) {
                        Icon(when(tab) {"home" -> Icons.Default.Home;"voices" -> Icons.Default.Person;"dub" -> VSIcons.Video;"dictate" -> VSIcons.Mic;else -> Icons.Default.Settings},null,
                            Modifier.size(22.dp).graphicsLayer {scaleX=iconScale;scaleY=iconScale},tint=contentColor)
                    }
                    Text(label,style=MaterialTheme.typography.labelSmall,fontWeight=if(selected) FontWeight.SemiBold else FontWeight.Normal,maxLines=1,overflow=TextOverflow.Ellipsis,
                        color=contentColor)
                }
            }
        }
    }
}
