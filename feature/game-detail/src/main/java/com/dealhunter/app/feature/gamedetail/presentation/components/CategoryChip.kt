package com.dealhunter.app.feature.gamedetail.presentation.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.StarRate
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.ConnectedTv
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.HdrOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tablet
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.dealhunter.app.core.domain.model.SteamCategory
import java.util.Locale

// IDs confirmados de categorias de acessibilidade da Steam.
private val ACCESSIBILITY_CATEGORY_IDS = setOf(
    13,  // Legendas disponíveis
    64,  // Texto de tamanho ajustável
    66,  // Alternativas de cores (modo daltônico)
    68,  // Controles de volume independentes
    69,  // Som estéreo
    70,  // Som surround
    74,  // Jogável sem precisar de reação rápida
    79,  // Salvamento a qualquer momento
)

// Palavras-chave como fallback para IDs desconhecidos de acessibilidade.
private val ACCESSIBILITY_KEYWORDS = listOf(
    "legenda", "daltônico", "daltonismo", "contraste", "narrador",
    "acessibilidade", "voz para texto", "texto para voz", "háptica",
    "descrição de áudio", "remapeamento", "interface ajustável",
    "ajuste de velocidade", "modo de assistência", "dificuldade ajustável",
    "opções de dificuldade", "pausa a qualquer momento",
    "texto de tamanho", "alternativas de cores", "volume independente",
    "reação rápida", "som estéreo", "som surround", "salvamento a qualquer",
    "conforto de câmera", "apenas com teclado", "narração da conversa",
    "narração de menus",
)

fun isAccessibilityCategory(category: SteamCategory): Boolean {
    if (category.id in ACCESSIBILITY_CATEGORY_IDS) return true
    val lower = category.description.lowercase(Locale.ROOT)
    return ACCESSIBILITY_KEYWORDS.any { lower.contains(it) }
}

@Composable
fun CategoryChip(category: SteamCategory) {
    val icon = categoryIcon(category)
    AssistChip(
        onClick = {},
        label = { Text(category.description, style = MaterialTheme.typography.labelSmall) },
        leadingIcon = icon?.let {
            { Icon(it, contentDescription = null, modifier = Modifier.size(14.dp)) }
        },
    )
}

private fun categoryIcon(category: SteamCategory): ImageVector? =
    categoryIconById(category.id) ?: categoryIconByDescription(category.description)

private fun categoryIconById(id: Int): ImageVector? = when (id) {
    2 -> Icons.Default.Person          // Um jogador
    1 -> Icons.Default.Group           // Multijogador
    9 -> Icons.Default.Groups          // Cooperativo
    24 -> Icons.Default.Splitscreen    // Tela dividida/compartilhada
    36 -> Icons.Default.SportsMma      // JxJ on-line (Online PvP)
    37 -> Icons.Default.ConnectedTv    // Remote Play Together
    38 -> Icons.Default.Handshake      // Cooperativo on-line
    39 -> Icons.Default.Handshake      // Co-op on-line (ID alternativo)
    47 -> Icons.Default.SportsMma      // JxJ local
    49 -> Icons.Default.SportsMma      // JxJ (PvP)
    62 -> Icons.Default.FamilyRestroom // Compartilhamento em família
    22 -> Icons.Default.EmojiEvents    // Conquistas Steam
    28 -> Icons.Default.Gamepad        // Compat. total com controle
    29 -> Icons.Default.ViewCarousel   // Cartas Colecionáveis Steam
    23 -> Icons.Default.Cloud          // Nuvem Steam
    41 -> Icons.Default.PhoneAndroid   // Remote Play no celular
    42 -> Icons.Default.Tablet         // Remote Play no tablet
    43 -> Icons.Default.Tv             // Remote Play na TV
    76 -> Icons.Default.HdrOn          // HDR Disponível
    else -> null
}

// Fallback: cobre variações de ID ou descrições regionais não mapeadas por ID.
private fun categoryIconByDescription(description: String): ImageVector? {
    val d = description.lowercase(Locale.ROOT)
    return when {
        d.contains("remote play together")                          -> Icons.Default.ConnectedTv
        d.contains("jxj on-line") || d.contains("pvp on-line")     -> Icons.Default.SportsMma
        d.contains("jxj") || d.contains("pvp")                     -> Icons.Default.SportsMma
        d.contains("cooperativo on-line") || d.contains("co-op on-line") -> Icons.Default.Handshake
        d.contains("rede local") || d.contains("lan")               -> Icons.Default.Lan
        d.contains("cooperativo") || d.contains("co-op")           -> Icons.Default.Groups
        d.contains("tela dividida") || d.contains("split")         -> Icons.Default.Splitscreen
        d.contains("hdr")                                           -> Icons.Default.HdrOn
        d.contains("mmo")                                           -> Icons.Default.Public
        d.contains("multijogador") || d.contains("multiplayer")    -> Icons.Default.Group
        d.contains("jogador único") || d.contains("single")        -> Icons.Default.Person
        d.contains("conteúdo adicional") || d.contains("additional content") -> Icons.Default.Extension
        d.contains("classificações steam") || d.contains("steam ratings") -> Icons.Default.StarRate
        d.contains("linha do tempo")                                    -> Icons.Default.Timeline
        d.contains("estatísticas") || d.contains("statistics")         -> Icons.Default.BarChart
        d.contains("antitrapaça") || d.contains("anti-cheat")          -> Icons.Default.Security
        d.contains("oficina") || d.contains("workshop")                -> Icons.Default.Build
        d.contains("compras em aplicativo") || d.contains("in-app")    -> Icons.Default.ShoppingCart
        d.contains("conquistas")                                    -> Icons.Default.EmojiEvents
        d.contains("família")                                       -> Icons.Default.FamilyRestroom
        d.contains("nuvem")                                         -> Icons.Default.Cloud
        d.contains("controle") && !d.contains("volume")            -> Icons.Default.Gamepad
        d.contains("celular") || d.contains("smartphone")          -> Icons.Default.PhoneAndroid
        d.contains("tablet")                                        -> Icons.Default.Tablet
        d.contains("remoto") && d.contains("tv")                   -> Icons.Default.Tv
        else                                                        -> null
    }
}
