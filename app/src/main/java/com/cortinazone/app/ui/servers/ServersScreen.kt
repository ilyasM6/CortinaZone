package com.cortinazone.app.ui.servers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cortinazone.app.CortinaApp
import com.cortinazone.app.domain.model.type
import com.cortinazone.app.ui.components.tvFocusBorder
import com.cortinazone.app.ui.i18n.t
import com.cortinazone.app.ui.theme.NightBlue
import com.cortinazone.app.ui.theme.TextSoft

@Composable
fun ServersScreen(
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onQr: () -> Unit,
    onEdit: (String) -> Unit,
) {
    val repo = (LocalContext.current.applicationContext as CortinaApp).container.servers
    val servers by repo.servers.collectAsState()
    val activeId by repo.activeId.collectAsState()

    // TV : sans focus initial, la télécommande ne pilote pas l'écran.
    val backFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { backFocus.requestFocus() } }

    Column(Modifier.fillMaxSize().background(NightBlue).statusBarsPadding().padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                onClick = onBack,
                modifier = Modifier.tvFocusBorder().focusRequester(backFocus),
            ) { Text(t("← Retour")) }
            Spacer(Modifier.width(12.dp))
            Text(t("Serveurs"), color = Color.White, fontSize = 24.sp, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = onQr, modifier = Modifier.tvFocusBorder()) { Text(t("▣ Code QR")) }
            Spacer(Modifier.width(10.dp))
            Button(onClick = onAdd, modifier = Modifier.tvFocusBorder()) { Text(t("+ Ajouter")) }
        }
        Spacer(Modifier.height(16.dp))

        if (servers.isEmpty()) {
            Text(t("Aucun serveur. Ajoutez un serveur Xtream, Stalker ou M3U."), color = TextSoft)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onAdd, modifier = Modifier.tvFocusBorder()) { Text(t("+ Ajouter manuellement")) }
                OutlinedButton(onClick = onQr, modifier = Modifier.tvFocusBorder()) { Text(t("▣ Scanner un code QR")) }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(servers, key = { it.id }) { srv ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = srv.id == activeId, onClick = { repo.setActive(srv.id) })
                    Column(Modifier.weight(1f)) {
                        Text(srv.name, color = Color.White)
                        Text(srv.type.name, color = TextSoft, fontSize = 12.sp)
                    }
                    TextButton(onClick = { onEdit(srv.id) }, modifier = Modifier.tvFocusBorder()) { Text(t("Modifier")) }
                    TextButton(onClick = { repo.delete(srv.id) }, modifier = Modifier.tvFocusBorder()) { Text(t("Supprimer")) }
                }
            }
        }
    }
}
