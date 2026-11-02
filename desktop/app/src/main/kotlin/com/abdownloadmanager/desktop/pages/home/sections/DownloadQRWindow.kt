package com.abdownloadmanager.desktop.pages.home.sections

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.v2.WindowBoundsProvider
import androidx.compose.ui.window.v2.WindowPositionProvider
import androidx.compose.ui.window.v2.WindowSizeProvider
import androidx.compose.ui.window.v2.rememberWindowState
import com.abdownloadmanager.desktop.window.custom.CustomWindow
import com.abdownloadmanager.desktop.window.custom.rememberWindowController
import com.abdownloadmanager.resources.Res
import com.abdownloadmanager.shared.pages.home.CopyDownloadAsQRCode
import com.abdownloadmanager.shared.ui.widget.PrimaryMainActionButton
import com.abdownloadmanager.shared.util.ClipboardUtil
import com.abdownloadmanager.shared.util.qrcode.CreatedQRCode
import com.abdownloadmanager.shared.util.qrcode.QRCodeCreator
import com.abdownloadmanager.shared.util.ui.myColors
import com.abdownloadmanager.shared.util.ui.theme.LocalUiScale
import com.abdownloadmanager.shared.util.ui.theme.mySpacings
import io.github.alexzhirkevich.qrose.options.QrBrush
import io.github.alexzhirkevich.qrose.options.QrColors
import io.github.alexzhirkevich.qrose.options.solid
import io.github.alexzhirkevich.qrose.rememberQrCodePainter
import ir.amirab.util.compose.resources.myStringResource
import ir.amirab.util.desktop.screen.applyUiScale
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.time.Duration.Companion.milliseconds


@Composable
fun DownloadQRWindow(
    data: CopyDownloadAsQRCode,
    onClose: () -> Unit,
) {
    CustomWindow(
        state = rememberWindowState(
            initialBoundsProvider = WindowBoundsProvider(
                sizeProvider = WindowSizeProvider.Fixed(
                    size = DpSize(width = 400.dp, height = 400.dp)
                        .applyUiScale(LocalUiScale.current),
                ),
                positionProvider = WindowPositionProvider.CenteredOnScreen
            )
        ),
        windowController = rememberWindowController(
            title = data.title.rememberString(),
        ),
        onCloseRequest = onClose,
        content = {
            DownloadQRPage(data)
        },
    )
}

@Composable
private fun DownloadQRPage(
    state: CopyDownloadAsQRCode,
) {
    val data = remember(state.qrCode) {
        QRCodeCreator.createQRCode(state.qrCode)
    }
    var currentQRCode by remember(data) {
        mutableStateOf(data.firstItem())
    }
    var currentItem by remember { mutableIntStateOf(0) }
    var totalItems by remember { mutableIntStateOf(1) }
    LaunchedEffect(data) {
        currentItem = 0
        val itemsToShow = (data as? CreatedQRCode.Multiple)?.items ?: return@LaunchedEffect
        totalItems = itemsToShow.size
        while (isActive) {
            val lastItemBeforeSleep = currentItem
            delay(QRCodeCreator.MULTI_QR_DELAY_MILLIS.milliseconds)
            if (lastItemBeforeSleep != currentItem) {
                // manually changed
                continue
            }
            currentItem = if (currentItem < totalItems - 1) {
                currentItem + 1
            } else {
                0
            }
            currentQRCode = itemsToShow[currentItem]
        }
    }
    val painter = rememberQrCodePainter(
        data = currentQRCode,
        colors = QrColors(
            dark = QrBrush.solid(myColors.onBackground),
            light = QrBrush.solid(myColors.background),
        ),
    )
    Column(
        Modifier.fillMaxSize().padding(16.dp),
    ) {
        Image(
            painter = painter,
            contentDescription = null,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        )
        if (totalItems > 1) {
            Spacer(modifier = Modifier.height(8.dp))
            RenderParts(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(mySpacings.thumbSize / 2)
                    .clip(CircleShape)
                    .background(myColors.surface),
                total = totalItems,
                current = currentItem,
                onItemSelected = { selectedIndex ->
                    currentItem = selectedIndex
                    (data as? CreatedQRCode.Multiple)?.items?.getOrNull(currentItem)?.let {
                        currentQRCode = it
                    }
                },
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        PrimaryMainActionButton(
            text = myStringResource(Res.string.copy),
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                ClipboardUtil.copy(data.getFull())
            }
        )
    }
}

@Composable
private fun RenderParts(
    total: Int,
    current: Int,
    modifier: Modifier = Modifier,
    onItemSelected: (Int) -> Unit,
) {
    val colors = myColors
    Row(modifier) {
        repeat(total) {
            key(it) {
                Box(
                    Modifier
                        .clickable {
                            onItemSelected(it)
                        }
                        .fillMaxHeight()
                        .weight(1f)
                        .background(
                            animateColorAsState(
                                if (it == current) {
                                    colors.primary
                                } else {
                                    colors.surface
                                }
                            ).value
                        )
                )
            }
        }
    }
}
