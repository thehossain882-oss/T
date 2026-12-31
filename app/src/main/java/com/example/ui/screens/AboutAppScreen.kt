package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.LocalNovaStrings
import com.example.ui.components.NovaOutlinedCard
import com.example.ui.components.NovaTopBar
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaGold
import com.example.ui.theme.NovaNavy
import com.example.ui.theme.NovaNavyDeep
import com.example.ui.theme.NovaRoyalBlue
import com.example.ui.theme.NovaThemeDefaults

@Composable
fun AboutAppScreen(onBack: () -> Unit) {
    val strings = LocalNovaStrings.current
    val semantic = NovaThemeDefaults.colors
    val isBn = strings.language == AppLanguage.BENGALI

    Scaffold(
        topBar = {
            NovaTopBar(
                title = strings.aboutApp,
                subtitle = strings.appName,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Brand Showcase Card featuring supplied full logo
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = NovaNavy,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.verticalGradient(listOf(NovaNavyDeep, NovaNavy, NovaRoyalBlue.copy(alpha = 0.72f)))
                        )
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(R.drawable.nova_logo_full),
                        contentDescription = "NOVA-1.0 official logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(190.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .border(
                                width = 1.5.dp,
                                color = NovaCyan.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(24.dp)
                            )
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = strings.appName,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                    Text(
                        text = strings.tagline,
                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                        color = NovaCyan
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = NovaGold,
                        contentColor = NovaNavyDeep,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "Version 1.0 • Native Android",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Founder & Project Creator Card (exact spelling, zero invented claims)
            NovaOutlinedCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(semantic.goldCardBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = "Founder",
                            tint = semantic.goldCardIcon,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = if (isBn) "প্রতিষ্ঠাতা ও নির্মাতা" else "Founder & Project Creator",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = strings.founderName,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // App Information Card
            NovaOutlinedCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.appInfo,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    AboutInfoRow(
                        icon = Icons.Rounded.School,
                        title = if (isBn) "লক্ষ্য দর্শক" else "Audience",
                        value = if (isBn) "ষষ্ঠ থেকে দশম শ্রেণির শিক্ষার্থী ও শিক্ষক" else "Classes 6 to 10 students & teachers"
                    )
                    AboutInfoRow(
                        icon = Icons.Rounded.Translate,
                        title = if (isBn) "ভাষা" else "Languages",
                        value = "বাংলা (Primary) • English (Secondary)"
                    )
                    AboutInfoRow(
                        icon = Icons.Rounded.AutoStories,
                        title = if (isBn) "প্রধান বিভাগ" else "Primary Sections",
                        value = "Study Materials, PDF Library, Learning, Video Classes, Notice"
                    )
                    AboutInfoRow(
                        icon = Icons.Rounded.CloudDone,
                        title = if (isBn) "অফলাইন সাপোর্ট" else "Offline Cache",
                        value = if (isBn) "সক্রিয় (Firestore Persistent Cache)" else "Enabled (Firestore Persistent Cache)"
                    )
                    AboutInfoRow(
                        icon = Icons.Rounded.Security,
                        title = if (isBn) "নিরাপত্তা" else "Security",
                        value = if (isBn) "রোল-ভিত্তিক Firebase Security Rules" else "Role-based Firebase Security Rules"
                    )
                }
            }

            Text(
                text = "NOVA-1.0 • ${strings.tagline}\n${strings.createdByFounder}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
        }
    }
}

@Composable
private fun AboutInfoRow(icon: ImageVector, title: String, value: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
