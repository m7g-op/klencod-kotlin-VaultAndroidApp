package com.vault.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vault.app.domain.model.AccountCategory
import com.vault.app.domain.model.VaultEntry
import com.vault.app.security.VaultBiometricGate
import com.vault.app.ui.VaultUiState

@Composable
fun VaultListScreen(
    state: VaultUiState,
    biometricGate: VaultBiometricGate,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String?) -> Unit,
    onToggleFavorite: (VaultEntry) -> Unit,
    onCopySecret: (label: String, value: String) -> Unit,
    onAddClick: () -> Unit,
    onEditClick: (VaultEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val revealedIds = remember { mutableStateMapOf<String, Boolean>() }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("ابحث عن منصة، اسم مستخدم، أو ملاحظة...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = null)
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = state.selectedCategory == null,
                        onClick = { onCategorySelect(null) },
                        label = { Text("الكل (${state.entries.size})") }
                    )
                }
                items(AccountCategory.entries) { cat ->
                    FilterChip(
                        selected = state.selectedCategory == cat.name,
                        onClick = { onCategorySelect(cat.name) },
                        label = { Text(cat.labelAr) }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            val list = state.filteredEntries
            if (list.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (state.entries.isEmpty()) "لا توجد حسابات محفوظة بعد.\nاضغط + لإضافة أول حساب."
                        else "لا توجد نتائج مطابقة للبحث",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(list, key = { it.id }) { entry ->
                        val isRevealed = revealedIds[entry.id] == true
                        AccountCard(
                            entry = entry,
                            isRevealed = isRevealed,
                            onToggleReveal = {
                                if (isRevealed) {
                                    revealedIds[entry.id] = false
                                } else if (state.biometricEnabled && biometricGate.isAvailable()) {
                                    biometricGate.prompt(
                                        title = "كشف كلمة المرور",
                                        subtitle = "تحقق قبل عرض كلمة مرور ${entry.title}",
                                        onVerified = { revealedIds[entry.id] = true },
                                        onError = {}
                                    )
                                } else {
                                    revealedIds[entry.id] = true
                                }
                            },
                            onCopyUsername = { onCopySecret("اسم المستخدم", entry.username) },
                            onCopyPassword = {
                                if (state.biometricEnabled && biometricGate.isAvailable()) {
                                    biometricGate.prompt(
                                        title = "نسخ كلمة المرور",
                                        subtitle = "تحقق قبل نسخ كلمة مرور ${entry.title}",
                                        onVerified = { onCopySecret("كلمة المرور", entry.password) },
                                        onError = {}
                                    )
                                } else {
                                    onCopySecret("كلمة المرور", entry.password)
                                }
                            },
                            onToggleFavorite = { onToggleFavorite(entry) },
                            onClick = { onEditClick(entry) }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddClick,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "إضافة حساب")
        }
    }
}

@Composable
private fun AccountCard(
    entry: VaultEntry,
    isRevealed: Boolean,
    onToggleReveal: () -> Unit,
    onCopyUsername: () -> Unit,
    onCopyPassword: () -> Unit,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = entry.username,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (entry.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = "مفضلة",
                        tint = if (entry.isFavorite) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                AssistChip(
                    onClick = {},
                    label = { Text(AccountCategory.fromName(entry.category).labelAr) }
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (isRevealed) entry.password else "••••••••••",
                    style = MaterialTheme.typography.bodyMedium
                )
                IconButton(onClick = onToggleReveal) {
                    Icon(
                        imageVector = if (isRevealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = "إظهار/إخفاء"
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onCopyUsername) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("نسخ المستخدم")
                }
                TextButton(onClick = onCopyPassword) {
                    Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("نسخ كلمة المرور")
                }
            }
        }
    }
}
