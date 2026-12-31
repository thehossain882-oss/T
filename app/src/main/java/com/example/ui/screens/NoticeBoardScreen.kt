package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.LocalNovaStrings
import com.example.data.NoticeItem
import com.example.data.StudentProgressItem
import com.example.data.UiState
import com.example.ui.components.NovaBadgePill
import com.example.ui.components.NovaEmptyState
import com.example.ui.components.NovaErrorState
import com.example.ui.components.NovaLoadingState
import com.example.ui.components.NovaOutlinedCard
import com.example.ui.components.NovaTopBar
import com.example.ui.theme.NovaThemeDefaults

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoticeBoardScreen(
    noticesState: UiState<List<NoticeItem>>,
    progressItems: List<StudentProgressItem>,
    onBack: () -> Unit,
    onMarkNoticeRead: (NoticeItem) -> Unit
) {
    val strings = LocalNovaStrings.current
    val semantic = NovaThemeDefaults.colors
    var selectedNotice by remember { mutableStateOf<NoticeItem?>(null) }

    val readIds = remember(progressItems) {
        progressItems.filter { it.itemType == "notice" && it.readNotice }.map { it.itemId }.toSet()
    }

    if (selectedNotice != null) {
        val notice = selectedNotice!!
        BackHandler { selectedNotice = null }
        val isRead = notice.id in readIds
        Scaffold(
            topBar = {
                NovaTopBar(
                    title = strings.notice,
                    subtitle = notice.publishedDateLabel,
                    onBack = { selectedNotice = null }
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
                    .widthIn(max = 720.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (notice.important) {
                        NovaBadgePill(
                            text = strings.important,
                            containerColor = semantic.warningBg,
                            contentColor = semantic.warningFg
                        )
                    }
                    NovaBadgePill(
                        text = notice.category,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    NovaBadgePill(
                        text = if (isRead) strings.readLabel else strings.unreadLabel,
                        containerColor = if (isRead) semantic.successBg else MaterialTheme.colorScheme.primaryContainer,
                        contentColor = if (isRead) semantic.successFg else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = notice.title,
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${notice.publishedDateLabel} • ${notice.authorName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = notice.description,
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(modifier = Modifier.height(24.dp))
                if (!isRead) {
                    Button(
                        onClick = { onMarkNoticeRead(notice) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.markRead)
                    }
                }
            }
            }
        }
        return
    }

    Scaffold(
        topBar = {
            NovaTopBar(
                title = strings.notice,
                subtitle = strings.noticeDesc,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        when (noticesState) {
            is UiState.Loading -> NovaLoadingState(Modifier.padding(innerPadding))
            is UiState.Error -> NovaErrorState(message = noticesState.message, modifier = Modifier.padding(innerPadding))
            is UiState.Success -> {
                val sorted = remember(noticesState.data) {
                    noticesState.data.sortedWith(
                        compareByDescending<NoticeItem> { it.important }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
                }
                if (sorted.isEmpty()) {
                    NovaEmptyState(
                        title = strings.notice,
                        message = strings.emptyNotices,
                        icon = Icons.Rounded.Campaign,
                        modifier = Modifier.padding(innerPadding)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.TopCenter
                    ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(sorted, key = { it.id }) { notice ->
                            val isRead = notice.id in readIds
                            NovaOutlinedCard(
                                onClick = {
                                    onMarkNoticeRead(notice)
                                    selectedNotice = notice
                                },
                                modifier = Modifier.testTag("notice_card_${notice.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (notice.important) semantic.warningBg
                                                else MaterialTheme.colorScheme.primaryContainer
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (notice.important) Icons.Rounded.PriorityHigh else Icons.Rounded.Campaign,
                                            contentDescription = null,
                                            tint = if (notice.important) semantic.warningFg else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            itemVerticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (notice.important) {
                                                NovaBadgePill(
                                                    text = strings.important,
                                                    containerColor = semantic.warningBg,
                                                    contentColor = semantic.warningFg
                                                )
                                            }
                                            if (!isRead) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.secondary)
                                                )
                                            }
                                            Text(
                                                text = notice.publishedDateLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = notice.title,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = if (isRead) FontWeight.Medium else FontWeight.Bold
                                            ),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = notice.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }
                }
            }
        }
    }
}
