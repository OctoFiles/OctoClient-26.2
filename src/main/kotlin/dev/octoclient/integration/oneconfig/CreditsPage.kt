@file:OptIn(org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi::class)

package dev.octoclient.integration.oneconfig

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.octoclient.OctoClient
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPage
import org.polyfrost.oneconfig.api.ui.v1.page.PageGroup
import org.polyfrost.oneconfig.api.ui.v1.page.PageText

private val CARD_BG = Color(0xFF2B2D3A)
private val ACCENT = Color(0xFFC4A6FF)
private val TEXT_DIM = Color(0xFF9AA0B4)

/**
 * The Credits entry of the OneConfig sidebar: who makes OctoClient, what it is built with and
 * where to report problems. OneConfig's own Credits screen is built from private, hard-coded
 * Polyfrost data and offers no hook, so the client shows its own credits page instead.
 */
@OptIn(ExperimentalOneConfigUiApi::class)
class OctoCreditsOneConfigPage : OneConfigPage(
    "octoclient:credits",
    PageText.Companion.translatable("octoclient.page.credits", "Credits"),
    "profiles",
    PageGroup.MODS_AND_OPTIONS
) {
    override val order: Int = 3

    @Composable
    override fun Content() {
        OctoCredits()
    }
}

/** The credits themselves: a heading plus one card per group. */
@Composable
fun OctoCredits() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "OctoClient",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "v" + OctoClient.VERSION,
                color = TEXT_DIM,
                fontSize = 12.sp
            )
        }
        Text(
            text = "Dark utility client for Minecraft 26.2 (Fabric) with its own " +
                    "module catalog, HUD editor and cosmetics.",
            color = TEXT_DIM,
            fontSize = 12.sp
        )
        CreditsCard(
            "Project",
            listOf(
                "OctoClient",
                "Minecraft 26.2 · Fabric · Java 25",
                "github.com/OctoFiles/octoclient"
            )
        )
        CreditsCard(
            "Development",
            listOf(
                "Built by the OctoClient team.",
                "Bugs and ideas: GitHub Issues in the project repository."
            )
        )
        CreditsCard(
            "Built with",
            listOf(
                "OneConfig — settings, keybinds and HUD editor",
                "PolyCompose — Compose UI in the menu",
                "Fabric Loader and Fabric API",
                "Kotlin"
            )
        )
        CreditsCard(
            "Thanks",
            listOf(
                "Thanks to everyone who tests OctoClient, reports bugs and " +
                        "suggests improvements."
            )
        )
    }
}

@Composable
private fun CreditsCard(title: String, rows: List<String>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CARD_BG)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            color = ACCENT,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
        rows.forEach { row ->
            Text(
                text = row,
                color = Color.White.copy(alpha = 0.86f),
                fontSize = 12.sp
            )
        }
    }
}

/** JVM-level factory for the Java side, which registers the page. */
@Suppress("unused")
fun octoCreditsPage(): OneConfigPage = OctoCreditsOneConfigPage()
