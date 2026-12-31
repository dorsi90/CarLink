package com.carlink.app.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.carlink.app.R
import com.carlink.app.ui.Route
import com.carlink.app.ui.components.CarLinkMark
import com.carlink.app.ui.components.TertiaryButton
import com.carlink.app.ui.components.engineName
import com.carlink.app.ui.components.formatElapsed
import com.carlink.app.ui.components.isolate
import com.carlink.app.ui.components.phoneIcon
import com.carlink.app.ui.components.rememberElapsedMillis
import com.carlink.app.ui.offersAndroidAutoOnScreen
import com.carlink.app.ui.premium.Atmosphere
import com.carlink.app.ui.premium.DialReading
import com.carlink.app.ui.premium.GlassButton
import com.carlink.app.ui.premium.GlassCard
import com.carlink.app.ui.premium.IconTile
import com.carlink.app.ui.premium.IonButton
import com.carlink.app.ui.premium.LinkDial
import com.carlink.app.ui.premium.ProgressLine
import com.carlink.app.ui.premium.RoundGlassIconButton
import com.carlink.app.ui.premium.TellTale
import com.carlink.app.ui.premium.TransportBadge
import com.carlink.app.ui.premium.TransportInline
import com.carlink.app.ui.premium.transportIcon
import com.carlink.app.ui.premium.wirelessPathName
import com.carlink.app.ui.settings.connectionMethodLabel
import com.carlink.app.ui.theme.CarLinkTokens
import com.carlink.app.ui.theme.CarMotion
import com.carlink.app.ui.theme.LocalReduceMotion
import com.carlink.app.ui.theme.UiProfile
import com.carlink.app.ui.theme.WidthClass
import com.carlink.core.detect.PhonesRepository
import com.carlink.core.connection.WifiDirectCrashGuard
import com.carlink.core.core.Engine
import com.carlink.core.core.LinkNoticeKind
import com.carlink.core.core.LinkProblem
import com.carlink.core.core.LinkState
import com.carlink.core.core.PhoneKind
import com.carlink.core.core.Transport
import com.carlink.core.settings.ConnectionMethod

/** The state's light: Ion while ready or connecting, Live when connected, Fault, Caution, or neutral. */
@Composable
private fun modeColor(mode: HomeMode): Color = when (mode) {
    HomeMode.CONNECTED -> CarLinkTokens.colors.success
    HomeMode.CONNECTING, HomeMode.READY_PHONE, HomeMode.CABLE_ONLY -> MaterialTheme.colorScheme.primary
    HomeMode.FAILED -> MaterialTheme.colorScheme.error
    HomeMode.PERMISSION, HomeMode.BLUETOOTH_OFF, HomeMode.NOT_ANSWERING -> CarLinkTokens.colors.warning
    HomeMode.READY_EMPTY -> MaterialTheme.colorScheme.onSurfaceVariant
}

/** Where the dial sits, as fractions of the window, and its radius in px: the stage light follows it. */
private data class DialSpot(val center: Offset, val radius: Float)

/**
 * Home, "Instrument" (design/RESEARCH_HOME_V2.md §4): a link dial as the focal object, one
 * tell-tale, one sentence, one action, and the status bar docked to the bottom edge. Every
 * feature of the Flow layout is reachable here too: Finish setup card, battery chips, the
 * phones sheet (new phone, module phones, switching and pairing), auto-connect switch, the
 * failure actions, and Self Mode.
 */
@Composable
internal fun InstrumentHome(ui: HomeUi, actions: HomeActions, local: HomeLocal) {
    val mode = homeMode(ui.home, ui.permissionsNeeded, ui.cableOnly, ui.bluetoothViaModule)
    val layout = CarLinkTokens.layout
    val dimens = CarLinkTokens.dimens
    val car = CarLinkTokens.profile == UiProfile.CAR
    val dark = MaterialTheme.colorScheme.background.let { (it.red + it.green + it.blue) / 3f < 0.5f }
    var spot by remember { mutableStateOf<DialSpot?>(null) }
    val light = modeColor(mode).let { if (mode == HomeMode.READY_EMPTY) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else it }
    val fallbackCenter = if (layout.isLandscape) Offset(0.72f, 0.45f) else Offset(0.5f, 0.3f)

    Atmosphere(
        Modifier.fillMaxSize(),
        glow = light.copy(alpha = light.alpha * (if (dark) 0.85f else 0.6f) * (if (mode == HomeMode.FAILED) 0.55f else 1f)),
        glowCenter = spot?.center ?: fallbackCenter,
        glowRadius = spot?.radius?.times(2.1f),
        lightCenter = (spot?.center ?: fallbackCenter).let { Offset(it.x, it.y - 0.35f) },
        floor = true,
    ) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            TopBar(ui, onDiagnostics = { actions.navigate(Route.DIAGNOSTICS) },
                onSettings = { actions.navigate(Route.SETTINGS) })
            if (ui.overlayAsk && OverlayAsk.showsIn(mode)) InstrumentOverlayAsk(actions)
            if (ui.finishCount > 0 && mode != HomeMode.PERMISSION) {
                FinishSetupCard(ui.finishCount) { actions.navigate(Route.SETUP_FINISH) }
            }
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                val landscape = maxWidth > maxHeight && layout.width >= WidthClass.MEDIUM
                val compact = layout.width == WidthClass.COMPACT
                val margin = if (compact) dimens.compactMargin else dimens.screenMargin
                val taps = StatusTaps(onBluetooth = actions::chooseBluetooth, onNetwork = local.network,
                    onPhones = actions::openPhones)
                HomeStage(
                    Modifier.fillMaxSize().padding(start = margin, end = margin, bottom = if (car) dimens.gutter else dimens.targetGap * 2),
                    landscape = landscape,
                    statusGap = if (car) dimens.gutter * 1.5f else dimens.gutter,
                    columnGap = dimens.gutter * 2,
                    dialMin = if (car) 300.dp else 176.dp,
                    dialMax = if (car) 560.dp else 520.dp,
                    copy = { dense, steps -> HeroText(mode, ui, actions, local, dense, steps, centered = !landscape) },
                    panel = {
                        val items = statusItems(mode, ui, taps)
                        if (compact) StatusRows(items) else StatusPanel(items)
                    },
                    strip = { StatusStrip(statusItems(mode, ui, taps)) },
                    dial = {
                        HomeDial(mode, ui, Modifier.onGloballyPositioned { c ->
                            val root = c.findRootCoordinates().size
                            val pos = c.localToRoot(Offset(c.size.width / 2f, c.size.height / 2f))
                            if (root.width > 0 && root.height > 0) {
                                val next = DialSpot(Offset(pos.x / root.width, pos.y / root.height), c.size.width / 2f)
                                if (next != spot) spot = next
                            }
                        })
                    },
                )
            }
        }
    }
}

@Composable
private fun FinishSetupCard(count: Int, onClick: () -> Unit) {
    val dimens = CarLinkTokens.dimens
    val colors = CarLinkTokens.colors
    val car = CarLinkTokens.profile == UiProfile.CAR
    val margin = if (CarLinkTokens.layout.width == WidthClass.COMPACT) dimens.compactMargin else dimens.screenMargin
    GlassCard(
        Modifier.fillMaxWidth().padding(start = margin, end = margin, bottom = dimens.gutter * 0.8f),
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = dimens.gutter, vertical = if (car) 16.dp else 10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconTile(R.drawable.carlink_ic_check_circle, tint = MaterialTheme.colorScheme.primary, size = dimens.avatarRow)
            Spacer(Modifier.width(dimens.gutter))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.carlink_setup_finish_card, count),
                    style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(stringResource(R.string.carlink_setup_finish_card_detail),
                    style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceTertiary)
            }
            Icon(painterResource(R.drawable.carlink_ic_chevron_right), null, Modifier.size(dimens.iconTertiary),
                tint = colors.onSurfaceTertiary)
        }
    }
}

/** Instrument style for upstream's OverlayAsk: Allow opens Android's "Display over other apps" screen. */
@Composable
private fun InstrumentOverlayAsk(actions: HomeActions) {
    val dimens = CarLinkTokens.dimens
    val colors = CarLinkTokens.colors
    val car = CarLinkTokens.profile == UiProfile.CAR
    val margin = if (CarLinkTokens.layout.width == WidthClass.COMPACT) dimens.compactMargin else dimens.screenMargin
    GlassCard(
        Modifier.fillMaxWidth().padding(start = margin, end = margin, bottom = dimens.gutter * 0.8f),
        contentPadding = PaddingValues(horizontal = dimens.gutter, vertical = if (car) 16.dp else 10.dp),
    ) {
        Column {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconTile(R.drawable.carlink_ic_layers, tint = MaterialTheme.colorScheme.primary, size = dimens.avatarRow)
                Spacer(Modifier.width(dimens.gutter))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.carlink_home_overlay_ask_title),
                        style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(stringResource(R.string.carlink_home_overlay_ask_body),
                        style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceTertiary)
                }
            }
            Spacer(Modifier.height(dimens.gutter))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(dimens.targetGap),
                verticalArrangement = Arrangement.spacedBy(dimens.targetGap), itemVerticalAlignment = Alignment.CenterVertically) {
                IonButton(stringResource(R.string.carlink_setup_allow), { actions.fix(LinkProblem.OVERLAY) })
                GlassButton(stringResource(R.string.carlink_setup_not_now), actions::dismissOverlayAsk)
            }
        }
    }
}

/** One [HomeMessage] in the Instrument style; DIRECT_ONCE keeps the "Keep using it" action. */
@Composable
private fun InstrumentMessage(ui: HomeUi, actions: HomeActions, message: HomeMessage, topGap: Dp, modifier: Modifier = Modifier) {
    if (message == HomeMessage.DIRECT_ONCE) {
        val method = ui.network?.method?.takeIf { it != ConnectionMethod.WIFI_DIRECT } ?: return
        val type = connectionMethodLabel(method)
        Spacer(Modifier.height(topGap))
        InstrumentNotice(stringResource(message.text, type), R.drawable.carlink_ic_p2p, actions::closeMessage, modifier,
            action = stringResource(R.string.carlink_message_direct_keep) to actions::keepWifiDirect)
        return
    }
    Spacer(Modifier.height(topGap))
    InstrumentNotice(stringResource(message.text), R.drawable.carlink_ic_info, actions::closeMessage, modifier)
}

@Composable
private fun InstrumentNotice(text: String, @DrawableRes icon: Int, onClose: () -> Unit, modifier: Modifier = Modifier,
                             action: Pair<String, () -> Unit>? = null) {
    val dimens = CarLinkTokens.dimens
    val car = CarLinkTokens.profile == UiProfile.CAR
    GlassCard(modifier, contentPadding = PaddingValues(horizontal = dimens.gutter, vertical = if (car) 16.dp else 10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon, tint = MaterialTheme.colorScheme.primary, size = dimens.avatarRow)
            Spacer(Modifier.width(dimens.gutter))
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite })
            action?.let { (label, onClick) ->
                Spacer(Modifier.width(dimens.gutter * 0.5f))
                TertiaryButton(label, onClick)
            }
            Spacer(Modifier.width(dimens.gutter * 0.3f))
            RoundGlassIconButton(R.drawable.carlink_ic_close, stringResource(R.string.carlink_message_close), onClose)
        }
    }
}

@Composable
private fun TopBar(ui: HomeUi, onDiagnostics: () -> Unit, onSettings: () -> Unit) {
    val dimens = CarLinkTokens.dimens
    val car = CarLinkTokens.profile == UiProfile.CAR
    val margin = if (CarLinkTokens.layout.width == WidthClass.COMPACT) dimens.compactMargin else dimens.screenMargin
    Row(
        Modifier.fillMaxWidth().height(dimens.topBar + if (car) 8.dp else 0.dp).padding(horizontal = margin),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CarLinkMark(Modifier.size(if (car) 34.dp else 24.dp))
        Spacer(Modifier.width(if (car) 16.dp else 12.dp))
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.weight(1f))
        // The session phone's battery where the session names one, else the usual phone's.
        val sessionPhone = ui.home.link.phoneName?.let { n -> ui.home.phones.firstOrNull { it.name == n } }
        BatteryChips((sessionPhone ?: ui.home.defaultPhone)?.address)
        Spacer(Modifier.width(dimens.gutter * 0.6f))
        // The Flow dock's Diagnostics cell: even when idle, a tap from Home reaches it.
        RoundGlassIconButton(R.drawable.carlink_ic_monitor_heart, stringResource(R.string.carlink_home_diagnostics), onDiagnostics)
        Spacer(Modifier.width(8.dp))
        RoundGlassIconButton(R.drawable.carlink_ic_settings, stringResource(R.string.carlink_home_settings), onSettings)
    }
}

/** Which of the four attempt steps (Found, Identified, Linked, Picture) is in progress. */
private fun activeStep(link: LinkState): Int = when {
    link.step <= 1 -> 0
    link.step == 2 -> 1
    link.step == 3 -> 2
    else -> 3
}

/** The link dial with the state's glyph and reading in its core. */
@Composable
private fun HomeDial(mode: HomeMode, ui: HomeUi, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val colors = CarLinkTokens.colors
    val link = ui.home.link
    val color = modeColor(mode)
    val reading = when (mode) {
        HomeMode.CONNECTING -> DialReading(color, segments = 4, active = activeStep(link))
        // Held at the first step: its slot is marked, but nothing charges while the phone is silent.
        HomeMode.NOT_ANSWERING -> DialReading(color, segments = 4, active = 0, still = true)
        HomeMode.CONNECTED -> DialReading(color, progress = 1f)
        HomeMode.FAILED -> DialReading(color, progress = 1f, dimmed = true)
        HomeMode.READY_PHONE -> DialReading(color, armed = true)
        else -> DialReading(color)
    }
    val kind = when (link.engine) {
        Engine.CARPLAY -> PhoneKind.IPHONE
        Engine.ANDROID_AUTO -> PhoneKind.ANDROID
        null -> ui.home.defaultPhone?.kind ?: PhoneKind.UNKNOWN
    }
    val engine = link.engine?.let { engineName(it) } ?: ui.home.defaultPhone?.kind?.engine?.let { engineName(it) }
    LinkDial(reading, modifier) {
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val side = maxWidth
            val glyph = side * 0.34f
            val small = side < 150.dp
            val caption = if (small) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleSmall
            AnimatedContent(mode, transitionSpec = { fadeIn(tween(CarMotion.MEDIUM)) togetherWith fadeOut(tween(CarMotion.MEDIUM)) },
                label = "dial") { state ->
                Column(horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(side * 0.05f)) {
                    when (state) {
                        HomeMode.READY_EMPTY, HomeMode.PERMISSION -> CarLinkMark(Modifier.size(glyph))
                        HomeMode.BLUETOOTH_OFF -> Icon(painterResource(R.drawable.carlink_ic_bluetooth_disabled), null,
                            Modifier.size(glyph), tint = colors.warning)
                        HomeMode.CABLE_ONLY -> Icon(painterResource(R.drawable.carlink_ic_usb), null, Modifier.size(glyph),
                            tint = scheme.onSurface)
                        HomeMode.READY_PHONE, HomeMode.CONNECTING, HomeMode.NOT_ANSWERING -> Icon(painterResource(phoneIcon(kind)),
                            null, Modifier.size(glyph), tint = when (state) {
                                HomeMode.CONNECTING -> scheme.primary
                                HomeMode.NOT_ANSWERING -> colors.warning
                                else -> scheme.onSurface
                            })
                        HomeMode.CONNECTED -> {
                            val elapsed by rememberElapsedMillis(ui.home.connectedSince)
                            Icon(painterResource(R.drawable.carlink_ic_check_circle_filled), null, Modifier.size(glyph * 0.55f),
                                tint = colors.success)
                            Text(formatElapsed(elapsed), style = (if (small) MaterialTheme.typography.headlineMedium
                                else MaterialTheme.typography.displaySmall).tabular(), color = scheme.onSurface, maxLines = 1)
                        }
                        HomeMode.FAILED -> Icon(painterResource(R.drawable.carlink_ic_error_filled), null, Modifier.size(glyph),
                            tint = scheme.error)
                    }
                    val showEngine = engine != null && state != HomeMode.READY_EMPTY && state != HomeMode.PERMISSION &&
                        state != HomeMode.BLUETOOTH_OFF
                    if (showEngine) {
                        Text(engine!!, style = caption, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 2)
                    }
                    if (state == HomeMode.CONNECTED && link.transport != null && !small) {
                        // The instrument also says how the phone is linked: a plug or a wireless glyph.
                        val usb = link.transport == Transport.USB
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(painterResource(transportIcon(link.transport, ui.network?.path)), null,
                                Modifier.size(side * 0.08f), tint = colors.success)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(if (usb) R.string.carlink_transport_cable else R.string.carlink_transport_wireless)
                                .uppercase(java.util.Locale.ROOT), style = MaterialTheme.typography.labelSmall, color = colors.success,
                                maxLines = 1)
                        }
                    }
                    if (state == HomeMode.CONNECTING || state == HomeMode.NOT_ANSWERING) {
                        val step = if (state == HomeMode.NOT_ANSWERING) 0 else activeStep(link)
                        Text(stepNames()[step].uppercase(java.util.Locale.ROOT), style = MaterialTheme.typography.labelSmall,
                            color = if (state == HomeMode.NOT_ANSWERING) colors.warning else scheme.primary,
                            textAlign = TextAlign.Center, maxLines = 2)
                    }
                }
            }
        }
    }
}

/** Tabular figures so a running timer does not jitter. */
private fun TextStyle.tabular() = copy(fontFeatureSettings = "tnum")

/** Tell-tale, headline, body and actions for the current mode. */
@Composable
private fun HeroText(mode: HomeMode, ui: HomeUi, actions: HomeActions, local: HomeLocal, dense: Boolean, steps: Boolean,
                     centered: Boolean) {
    val reduceMotion = LocalReduceMotion.current
    AnimatedContent(mode, transitionSpec = {
        val duration = if (reduceMotion) 0 else CarMotion.MEDIUM
        (fadeIn(tween(duration)) + slideInVertically(tween(duration, easing = CarMotion.EmphasizedDecelerate)) { it / 12 }) togetherWith
            fadeOut(tween(duration / 2))
    }, label = "hero", contentAlignment = if (centered) Alignment.TopCenter else Alignment.TopStart) { state ->
        Column(Modifier.widthIn(max = 900.dp).then(if (centered) Modifier.fillMaxWidth() else Modifier),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start) {
            HeroCopy(state, ui, actions, local, dense, steps, centered)
        }
    }
}

@Composable
private fun ColumnScope.HeroCopy(mode: HomeMode, ui: HomeUi, actions: HomeActions, local: HomeLocal, dense: Boolean,
                                 steps: Boolean, centered: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val colors = CarLinkTokens.colors
    val dimens = CarLinkTokens.dimens
    val car = CarLinkTokens.profile == UiProfile.CAR
    // Dense: the variant Home falls back to when the window is short (tighter rhythm, no pill, no card body).
    val sectionGap = if (dense) dimens.gutter else dimens.gutter * 1.5f
    val align = if (centered) TextAlign.Center else TextAlign.Start
    val link = ui.home.link
    val engine = link.engine?.let { engineName(it) } ?: ""
    val phone = ui.home.defaultPhone
    val phoneName = isolate(link.phoneName ?: phone?.name ?: stringResource(R.string.carlink_home_kind_iphone))

    val eyebrow = when (mode) {
        HomeMode.PERMISSION -> R.string.carlink_home_eyebrow_setup
        HomeMode.CONNECTING -> R.string.carlink_home_eyebrow_connecting
        HomeMode.NOT_ANSWERING -> R.string.carlink_home_eyebrow_not_answering
        HomeMode.CONNECTED -> R.string.carlink_home_eyebrow_connected
        HomeMode.FAILED, HomeMode.BLUETOOTH_OFF -> R.string.carlink_home_eyebrow_problem
        else -> R.string.carlink_home_eyebrow_ready
    }
    TellTale(stringResource(eyebrow), modeColor(mode), pill = !dense)
    Spacer(Modifier.height(if (dense) 12.dp else if (car) 28.dp else 18.dp))

    val (title, body) = heroCopy(mode, ui)
    val titleStyle = when {
        title.length <= 14 -> MaterialTheme.typography.displayLarge
        title.length <= 26 -> MaterialTheme.typography.displayMedium
        else -> MaterialTheme.typography.displaySmall
    }
    Text(title, style = titleStyle.copy(lineBreak = LineBreak.Heading), color = scheme.onSurface, textAlign = align,
        modifier = Modifier.semantics { heading(); liveRegion = LiveRegionMode.Polite })
    if ((mode == HomeMode.CONNECTING || mode == HomeMode.NOT_ANSWERING || mode == HomeMode.CONNECTED) && link.transport != null) {
        // Cable or wireless, in words and a glyph, right under the headline.
        Spacer(Modifier.height(if (car) 18.dp else 12.dp))
        val usb = link.transport == Transport.USB
        val connected = mode == HomeMode.CONNECTED
        val lead = stringResource(when {
            usb && connected -> R.string.carlink_transport_connected_cable
            usb -> R.string.carlink_transport_connecting_cable
            connected -> R.string.carlink_transport_connected_wireless
            else -> R.string.carlink_transport_connecting_wireless
        })
        val path = ui.network?.path.takeIf { !usb }
        TransportBadge(
            transportIcon(link.transport, path),
            if (path != null) stringResource(R.string.carlink_transport_with_path, lead, wirelessPathName(path)) else lead,
            tint = if (connected) colors.success else modeColor(mode),
        )
    }
    Spacer(Modifier.height(if (car) 16.dp else 10.dp))
    // A reading measure of about 60 characters, so lines do not run across the whole stage.
    Text(body, Modifier.widthIn(max = if (car) 760.dp else 520.dp),
        style = MaterialTheme.typography.bodyLarge.copy(lineBreak = LineBreak.Paragraph),
        color = scheme.onSurfaceVariant, textAlign = align)
    // Why it is waiting (slower than usual, recovering, trying another path), in plain words.
    val notice = if (mode == HomeMode.CONNECTING && link.notice?.kind != LinkNoticeKind.USB_DROPPING) noticeText(link) else null
    if (notice != null) {
        Spacer(Modifier.height(if (car) 18.dp else 12.dp))
        NoticeLine(notice, noticeIcon(link))
    } else if (mode != HomeMode.FAILED) {
        ui.message?.let { message ->
            InstrumentMessage(ui, actions, message, topGap = if (car) 18.dp else 12.dp,
                modifier = Modifier.widthIn(max = if (car) 760.dp else 520.dp).fillMaxWidth())
        }
    }
    // A known phone's record: "Usually connects in 5 s by Wi-Fi Direct".
    val usual = ui.usual.takeIf { mode == HomeMode.READY_PHONE && it?.path == ui.network?.path }
    if (usual != null) {
        Spacer(Modifier.height(if (car) 14.dp else 8.dp))
        TransportInline(R.drawable.carlink_ic_schedule, usualText(usual), colors.onSurfaceTertiary)
    }

    // A failure names the step it stopped on: the timeline with that step in red.
    val failedAt = if (mode == HomeMode.FAILED) failedStep(link) else null
    if (failedAt != null) {
        Spacer(Modifier.height(sectionGap))
        ProgressLine(failureStepNames(link.transport), failedAt, failed = true, modifier = Modifier.widthIn(max = 720.dp))
    }

    if ((mode == HomeMode.CONNECTING || mode == HomeMode.NOT_ANSWERING) && steps) {
        Spacer(Modifier.height(sectionGap))
        val holding = mode == HomeMode.NOT_ANSWERING
        ProgressLine(stepNames(), if (holding) 0 else activeStep(link), failed = false, still = holding,
            modifier = Modifier.widthIn(max = 720.dp))
    }

    Spacer(Modifier.height(sectionGap))
    // Actions wrap to a second line on narrow windows instead of running off the edge.
    FlowRow(horizontalArrangement = Arrangement.spacedBy(dimens.targetGap, if (centered) Alignment.CenterHorizontally else Alignment.Start),
        verticalArrangement = Arrangement.spacedBy(dimens.targetGap), itemVerticalAlignment = Alignment.CenterVertically) {
        when (mode) {
            HomeMode.PERMISSION -> IonButton(stringResource(R.string.carlink_home_permission_action), actions::requestPermissions,
                icon = R.drawable.carlink_ic_check)
            HomeMode.BLUETOOTH_OFF -> IonButton(stringResource(R.string.carlink_home_bt_off_action), actions::openBluetoothSettings,
                icon = R.drawable.carlink_ic_bluetooth)
            // Phones pair with the module (its own settings), not through Android's pairing.
            HomeMode.READY_EMPTY -> if (ui.bluetoothViaModule) {
                GlassButton(stringResource(R.string.carlink_home_add_phone), actions::openPhones, icon = R.drawable.carlink_ic_add)
            } else {
                GlassButton(stringResource(R.string.carlink_home_pair_action), actions::pairPhone, icon = R.drawable.carlink_ic_bluetooth)
            }
            HomeMode.CABLE_ONLY -> IonButton(stringResource(R.string.carlink_home_how_to_connect), local.cableHelp,
                icon = R.drawable.carlink_ic_usb)
            HomeMode.READY_PHONE -> {
                phone?.let {
                    IonButton(stringResource(R.string.carlink_home_connect), { actions.connect(it) }, icon = R.drawable.carlink_ic_link)
                }
                GlassButton(stringResource(R.string.carlink_home_another_phone), actions::openPhones, icon = R.drawable.carlink_ic_add)
            }
            HomeMode.CONNECTING -> {
                if (link.notice?.kind == LinkNoticeKind.NO_PICTURE) {
                    IonButton(stringResource(R.string.carlink_home_direct_video_action), actions::turnOnDirectVideo,
                        icon = R.drawable.carlink_ic_display_settings)
                }
                if (androidWaiting(ui) && !sessionPhoneConnected(ui)) {
                    IonButton(stringResource(R.string.carlink_home_bluetooth_settings), actions::openBluetoothSettings,
                        icon = R.drawable.carlink_ic_bluetooth)
                }
                GlassButton(stringResource(R.string.carlink_home_cancel), actions::disconnect, icon = R.drawable.carlink_ic_close)
            }
            HomeMode.NOT_ANSWERING -> {
                // The session is still running: Try again restarts it, Cancel ends it.
                IonButton(stringResource(R.string.carlink_home_try_again), actions::retry, icon = R.drawable.carlink_ic_refresh)
                GlassButton(stringResource(R.string.carlink_home_cancel), actions::disconnect, icon = R.drawable.carlink_ic_close)
            }
            HomeMode.CONNECTED -> {
                IonButton(stringResource(R.string.carlink_home_return, engine), actions::returnToProjection,
                    icon = R.drawable.carlink_ic_play_arrow_filled)
                GlassButton(stringResource(R.string.carlink_home_disconnect), actions::disconnect, icon = R.drawable.carlink_ic_link_off)
            }
            HomeMode.FAILED -> FailureActions(ui, actions, local)
        }
    }
    if (ui.connection.offersAndroidAutoOnScreen(mode.isIdle())) {
        Spacer(Modifier.height(dimens.targetGap))
        GlassButton(stringResource(R.string.carlink_home_aa_on_screen), actions::startSelf, icon = R.drawable.carlink_ic_android)
    }
    if (ui.connection.autoConnectPaused && (mode == HomeMode.READY_PHONE || mode == HomeMode.READY_EMPTY)) {
        Spacer(Modifier.height(dimens.targetGap))
        FlowRow(itemVerticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.carlink_home_paused), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceTertiary)
            TertiaryButton(stringResource(R.string.carlink_home_resume), actions::resumeAutoConnect)
        }
    }
    // Ready: the same "Connect automatically" switch the Flow panel carries.
    if (mode == HomeMode.READY_PHONE || mode == HomeMode.READY_EMPTY) {
        Spacer(Modifier.height(sectionGap))
        val on = ui.connection.autoConnectBluetooth
        Row(
            Modifier.widthIn(max = 520.dp).toggleable(on, role = Role.Switch) { actions.setAutoConnect(it) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.carlink_home_auto_title), style = MaterialTheme.typography.bodyLarge,
                    color = scheme.onSurface)
                Text(stringResource(R.string.carlink_home_auto_body), style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceTertiary)
            }
            Spacer(Modifier.width(dimens.targetGap))
            Switch(checked = on, onCheckedChange = null)
        }
    }
    // Connected: switch to another known phone (the same confirmation as the Flow panel).
    if (mode == HomeMode.CONNECTED) {
        val others = ui.home.phones.filter {
            !PhonesRepository.isSessionPhone(it, link) && it.kind != PhoneKind.UNKNOWN
        }
        if (others.isNotEmpty()) {
            Spacer(Modifier.height(dimens.targetGap))
            Text(stringResource(R.string.carlink_home_switch_phone_heading), style = MaterialTheme.typography.labelLarge,
                color = colors.onSurfaceTertiary, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(dimens.targetGap, if (centered) Alignment.CenterHorizontally else Alignment.Start),
                verticalArrangement = Arrangement.spacedBy(dimens.targetGap), itemVerticalAlignment = Alignment.CenterVertically) {
                others.forEach { other ->
                    GlassButton(isolate(other.name), { local.switchTo(other) }, icon = phoneIcon(other.kind))
                }
            }
        }
    }
}

/** One failure action mapped for the Instrument stage. */
private class DialFailureAction(val text: String, @DrawableRes val icon: Int, val onClick: () -> Unit)

@Composable
private fun FailureActions(ui: HomeUi, actions: HomeActions, local: HomeLocal) {
    val fixes = failureActionsFor(ui).mapNotNull { failureFix(it, ui, actions, local) }
    val buttons = fixes.map { DialFailureAction(it.text, it.icon, it.onClick) } +
        DialFailureAction(stringResource(R.string.carlink_home_back), R.drawable.carlink_ic_check, actions::dismissFailure)
    buttons.forEachIndexed { index, button ->
        if (index == 0) IonButton(button.text, button.onClick, icon = button.icon)
        else GlassButton(button.text, button.onClick, icon = button.icon)
    }
}

/**
 * Home's stage. The status bar is docked to the bottom edge; the copy and the dial share the room
 * above it, side by side in [landscape] and stacked (dial first) otherwise.
 *
 * Nothing is ever clipped or cut short: the richest arrangement that fits wins. Status: [panel],
 * else the one-line [strip], else none; copy: regular, else dense (`copy(true, _)`: tighter
 * rhythm, no pill, no card body). The dial takes the room left, up to [dialMax], and steps aside
 * under [dialMin]; without it the copy shows the attempt's steps itself (`copy(_, true)`). The
 * stage only scrolls when even the dense copy is taller than the window (very large font scale).
 */
@Composable
private fun HomeStage(
    modifier: Modifier,
    landscape: Boolean,
    statusGap: Dp,
    columnGap: Dp,
    dialMin: Dp,
    dialMax: Dp,
    copy: @Composable (dense: Boolean, steps: Boolean) -> Unit,
    panel: @Composable () -> Unit,
    strip: @Composable () -> Unit,
    dial: @Composable () -> Unit,
) {
    BoxWithConstraints(modifier) {
        val viewport = constraints.maxHeight
        Layout(
            contents = listOf({ Box { copy(false, false) } }, { Box { copy(true, false) } },
                { Box { copy(false, true) } }, { Box { copy(true, true) } },
                { Box { panel() } }, { Box { strip() } }, { Box { dial() } }),
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        ) { slots, constraints ->
            val width = constraints.maxWidth
            val gap = statusGap.roundToPx()
            val colGap = columnGap.roundToPx()
            // Landscape: the copy keeps a little over half the width, the dial is centred in the rest.
            val copyWidth = if (landscape) (width * 0.55f).toInt() else width
            val loose = Constraints(maxWidth = copyWidth)
            val regular = slots[0].first().measure(loose)
            val dense = slots[1].first().measure(loose)
            val panelP = slots[4].first().measure(Constraints(maxWidth = width))
            val stripP = slots[5].first().measure(Constraints(maxWidth = width))
            fun room(status: Placeable?) = viewport - (status?.let { it.height + gap } ?: 0)
            val (firstCopy, status) = listOf(regular to panelP, regular to stripP, dense to panelP, dense to stripP,
                regular to null, dense to null).firstOrNull { (c, s) -> c.height <= room(s) } ?: (dense to stripP)
            var copyP: Placeable = firstCopy
            val stage = room(status)

            val dialGap = (columnGap * 0.75f).roundToPx()
            val side = if (landscape) minOf(width - copyWidth - colGap, stage, dialMax.roundToPx()) * 92 / 100
            else minOf(stage - copyP.height - dialGap, (width * 0.72f).toInt(), (viewport * 0.46f).toInt(), dialMax.roundToPx())
            val dialP = if (side >= dialMin.roundToPx()) slots[6].first().measure(Constraints.fixed(side, side)) else null
            if (dialP == null) {
                // No dial to show the attempt's progress: the copy names the steps, when that still fits.
                val regularSteps = if (copyP === regular) slots[2].first().measure(loose) else null
                copyP = when {
                    regularSteps != null && regularSteps.height <= stage -> regularSteps
                    else -> slots[3].first().measure(loose).takeIf { it.height <= stage } ?: copyP
                }
            }

            val stageHeight = maxOf(stage, copyP.height)
            val total = stageHeight + (status?.let { gap + it.height } ?: 0)
            val height = maxOf(total, viewport)
            layout(width, height) {
                if (landscape) {
                    copyP.place(0, (stageHeight - copyP.height) / 2)
                    dialP?.place(copyWidth + colGap + (width - copyWidth - colGap - dialP.width) / 2, (stageHeight - dialP.height) / 2)
                } else {
                    val group = copyP.height + (dialP?.let { it.height + dialGap } ?: 0)
                    var y = maxOf(0, (stageHeight - group) / 2)
                    dialP?.let { it.place((width - it.width) / 2, y); y += it.height + dialGap }
                    copyP.place((width - copyP.width) / 2, y)
                }
                // Docked: the status bar always sits on the bottom edge.
                status?.place(0, height - status.height)
            }
        }
    }
}
