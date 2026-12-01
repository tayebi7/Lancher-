package com.tayebi.islamiclauncher.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.tayebi.islamiclauncher.Engine
import com.tayebi.islamiclauncher.data.Channel

/** القنوات الجزائرية. url يبدأ بـ "live:" يعني بثاً مباشراً لقناة يوتيوب (embed/live_stream?channel=ID). */
val DZ_CHANNELS = listOf(
    Channel("الجزائرية الأولى", "https://youtu.be/Btl1DHYwLf0", "", "dz1"),
    Channel("AL24 News", "live:UC2TJu-b6OCHIxW-TvoF5NSQ", "", "al24"),
    Channel("Almagharibia TV", "live:UCwKS2U-DwjPZZvM6mSXPKgA", "", "almagharibia")
)

@Composable
fun DzTvScreen(e: Engine) {
    ScreenFrame("📺 " + s("dz_channels")) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.u)) {
            DZ_CHANNELS.forEach { ch ->
                FocusBox(Modifier.weight(1f).height(320.u), shape = RoundedCornerShape(28.u), onClick = { e.ytChannel = ch }) {
                    Column(Modifier.fillMaxSize().padding(20.u), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        val rid = androidx.compose.ui.platform.LocalContext.current.let { c -> c.resources.getIdentifier("dz_tv", "drawable", c.packageName) }
                        if (rid != 0) androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(rid), null, Modifier.size(120.u))
                        else T("📺", 90)
                        Spacer(Modifier.height(16.u))
                        T(ch.name, 34, C.White, FontWeight.Bold, align = TextAlign.Center, maxLines = 2)
                        T("▶ YouTube", 22, C.GoldSoft)
                    }
                }
            }
        }
    }
}
