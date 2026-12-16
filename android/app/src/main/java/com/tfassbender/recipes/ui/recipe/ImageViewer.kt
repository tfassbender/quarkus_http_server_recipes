package com.tfassbender.recipes.ui.recipe

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.tfassbender.recipes.R
import com.tfassbender.recipes.ui.OpenImage
import com.tfassbender.recipes.ui.common.IconButton
import com.tfassbender.recipes.ui.common.LocalContainer
import com.tfassbender.recipes.ui.theme.AppColors
import com.tfassbender.recipes.ui.theme.AppType

private const val MAX_ZOOM = 5f

/** An image on the whole screen: pinch or double tap to zoom, a tap closes it. */
@Composable
fun ImageViewer(image: OpenImage, onClose: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val view = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        var zoom by remember(view) { mutableFloatStateOf(1f) }
        var offset by remember(view) { mutableStateOf(Offset.Zero) }

        /** Keeps the point under the fingers in place and the image from leaving the screen. */
        fun zoomTo(newZoom: Float, center: Offset, pan: Offset = Offset.Zero) {
            val target = newZoom.coerceIn(1f, MAX_ZOOM)
            val fromMiddle = center - Offset(view.width / 2, view.height / 2)
            val moved = fromMiddle - (fromMiddle - offset) * (target / zoom) + pan
            val limit = Offset(view.width * (target - 1) / 2, view.height * (target - 1) / 2)
            zoom = target
            offset = Offset(moved.x.coerceIn(-limit.x, limit.x), moved.y.coerceIn(-limit.y, limit.y))
        }

        AsyncImage(
            model = LocalContainer.current.repository.imageUrl(image.path),
            contentDescription = image.caption,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(view) { detectTransformGestures { center, pan, change, _ -> zoomTo(zoom * change, center, pan) } }
                .pointerInput(view) { detectTapGestures(onTap = { onClose() }, onDoubleTap = { if (zoom > 1f) zoomTo(1f, it) else zoomTo(2.5f, it) }) }
                .graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                    translationX = offset.x
                    translationY = offset.y
                },
        )
        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp)) {
            IconButton(R.drawable.ic_x, stringResource(R.string.close), onClose, Modifier.align(Alignment.TopEnd).background(AppColors.surfaceHigh, CircleShape))
            if (image.caption != null && zoom == 1f) {
                Text(
                    image.caption, style = AppType.body, textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.BottomCenter).background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}
