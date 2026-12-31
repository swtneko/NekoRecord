package tcuongdz.neko.record.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val devLinks = listOf(
    "YouTube" to "https://youtube.com/@meotong.015",
    "TikTok" to "https://www.tiktok.com/@meotong.015",
    "Threads" to "https://www.threads.com/@andanhbacham",
    "Facebook" to "https://www.facebook.com/share/1G1iaYXicB/"
)

/** Developer credit shown at the bottom of the settings menu (all themes). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeveloperInfo(modifier: Modifier = Modifier) {
    val uri = LocalUriHandler.current
    val color = MaterialTheme.colorScheme.onBackground
    val link = MaterialTheme.colorScheme.primary
    Column(
        modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Nhà phát triển",
            fontSize = 12.sp,
            color = color.copy(alpha = 0.6f),
            textAlign = TextAlign.Center
        )
        Text(
            "Neko Archive",
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            color = color,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            devLinks.forEach { (name, url) ->
                ClickableText(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = link, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline)) { append(name) }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    onClick = { runCatching { uri.openUri(url) } }
                )
            }
        }
    }
}
