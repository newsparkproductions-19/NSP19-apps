package com.nsp.linguaroots.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nsp.linguaroots.R
import com.nsp.linguaroots.config.AppConfig
import com.nsp.linguaroots.data.UserState
import com.nsp.linguaroots.ui.theme.LocalSuccessColor
import com.nsp.linguaroots.ui.theme.col
import java.io.File

/**
 * Background colour that flashes green when [correct] becomes true, then settles to a soft green.
 * Returns transparent when the flash is switched off in config or the answer isn't correct.
 */
@Composable
fun flashColor(correct: Boolean, enabled: Boolean): Color {
    val success = LocalSuccessColor.current
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(correct, enabled) {
        if (correct && enabled) {
            alpha.snapTo(0.9f)
            alpha.animateTo(0.25f, tween(durationMillis = 600))
        } else {
            alpha.snapTo(0f)
        }
    }
    return success.copy(alpha = alpha.value)
}

fun initials(name: String): String =
    name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2)
        .joinToString("") { it.take(1).uppercase() }

/** Round avatar: the learner's photo, an emoji, or their initials on a colour. */
@Composable
fun Avatar(user: UserState, config: AppConfig, photo: File, size: Dp = 48.dp) {
    val colors = config.avatarColors
    val bg = if (user.avatarArgb != 0) Color(user.avatarArgb)
    else col(colors.getOrElse(user.avatarColor) { colors.firstOrNull() ?: "#B5532E" }, "#B5532E")
    val image = remember(user.avatarVersion, user.avatarType) {
        if (user.avatarType == "photo" && photo.exists()) BitmapFactory.decodeFile(photo.path)?.asImageBitmap() else null
    }
    val label = stringResource(R.string.profile_picture)
    Box(
        modifier = Modifier.size(size).clip(CircleShape).background(bg).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        val ink = if (bg.luminance() > 0.4f) Color.Black else Color.White
        when {
            image != null -> Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            user.avatarType == "emoji" && user.avatarEmoji.isNotBlank() ->
                Text(user.avatarEmoji, fontSize = (size.value * 0.5f).sp)
            user.avatarType == "initials" && user.avatarText.isNotBlank() ->
                Text(user.avatarText, color = ink, fontSize = (size.value * 0.4f).sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            initials(user.profileName).isNotEmpty() ->
                Text(initials(user.profileName), color = ink, fontSize = (size.value * 0.4f).sp, fontWeight = FontWeight.SemiBold)
            else -> Text("🙂", fontSize = (size.value * 0.5f).sp)
        }
    }
}

/** Opens the phone's email app with the message filled in. Shows the address if no email app exists. */
fun sendEmail(context: Context, to: String, subject: String, body: String) {
    val uri = Uri.parse("mailto:$to?subject=" + Uri.encode(subject) + "&body=" + Uri.encode(body))
    val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
        putExtra(Intent.EXTRA_EMAIL, arrayOf(to))
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, context.getString(R.string.no_email_app, to), Toast.LENGTH_LONG).show()
    }
}
