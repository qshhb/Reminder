package com.qshhb.reminder.ui.easteregg

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** noteId 由入口抽取并写入导航参数，同一次打开中的重组、旋转与恢复不会重新抽取。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SecretNoteScreen(
    noteId: String?,
    onNavigateBack: () -> Unit
) {
    // 覆盖安装时若删除了正在查看的便签，展示首张仍存在的便签。
    val note = SecretNotes.findById(noteId) ?: SecretNotes.entries.firstOrNull()
    val colors = MaterialTheme.colorScheme
    val paperColor = lerp(colors.surfaceContainerLow, colors.secondaryContainer, 0.55f)

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = { Text("写给你") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (note == null) {
                Text("暂时没有便签", color = colors.onSurfaceVariant)
            } else {
                Box(modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        shape = RoundedCornerShape(
                            topStart = 6.dp,
                            topEnd = 24.dp,
                            bottomEnd = 6.dp,
                            bottomStart = 6.dp
                        ),
                        colors = CardDefaults.cardColors(
                            containerColor = paperColor,
                            contentColor = colors.onSurface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        SelectionContainer {
                            Column(
                                modifier = Modifier.padding(horizontal = 28.dp, vertical = 40.dp),
                                verticalArrangement = Arrangement.spacedBy(24.dp)
                            ) {
                                Text(
                                    text = note.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = note.body,
                                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 30.sp)
                                )
                                if (note.signature.isNotBlank()) {
                                    Text(
                                        text = note.signature,
                                        modifier = Modifier.fillMaxWidth(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        textAlign = TextAlign.End,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    // 便签顶部的纸胶带，颜色跟随应用主题。
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .width(76.dp)
                            .height(24.dp)
                            .background(colors.primary.copy(alpha = 0.18f), RoundedCornerShape(2.dp))
                    )
                }
            }
        }
    }
}
