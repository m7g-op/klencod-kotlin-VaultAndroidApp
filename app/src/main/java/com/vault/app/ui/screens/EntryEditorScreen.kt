package com.vault.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.vault.app.domain.model.AccountCategory
import com.vault.app.domain.model.VaultEntry
import com.vault.app.domain.usecase.PasswordGenerator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryEditorScreen(
    existing: VaultEntry?,
    onSave: (VaultEntry) -> Unit,
    onDelete: (() -> Unit)?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var username by remember { mutableStateOf(existing?.username ?: "") }
    var password by remember { mutableStateOf(existing?.password ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: AccountCategory.SOCIAL.name) }
    var isFavorite by remember { mutableStateOf(existing?.isFavorite ?: false) }

    var pwLength by remember { mutableFloatStateOf(18f) }
    val strength = remember(password) { PasswordGenerator.evaluate(password) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
            }
            Text(
                text = if (existing == null) "إضافة حساب جديد" else "تعديل الحساب",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "حذف",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("المنصة / العنوان (مثال: TikTok، YouTube، بنك)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("اسم المستخدم / البريد / الهاتف") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("كلمة المرور") },
            singleLine = true,
            trailingIcon = {
                IconButton(
                    onClick = { password = PasswordGenerator.generate(length = pwLength.toInt()) }
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = "توليد كلمة مرور")
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "قوة كلمة المرور: ${strength.labelAr}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(12.dp))
            LinearProgressIndicator(
                progress = { strength.score },
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = "طول المولد: ${pwLength.toInt()} حرف",
            style = MaterialTheme.typography.bodySmall
        )
        Slider(
            value = pwLength,
            onValueChange = { pwLength = it },
            valueRange = 12f..32f,
            steps = 19
        )

        Spacer(Modifier.height(8.dp))
        Text("التصنيف", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AccountCategory.entries) { cat ->
                FilterChip(
                    selected = category == cat.name,
                    onClick = { category = cat.name },
                    label = { Text(cat.labelAr) }
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = isFavorite, onCheckedChange = { isFavorite = it })
            Text("إضافة إلى المفضلة")
        }

        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("ملاحظات مشفرة (أرقام احتياطية، أسئلة أمان...)") },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                onSave(
                    VaultEntry(
                        id = existing?.id ?: "",
                        title = title.trim(),
                        username = username.trim(),
                        password = password,
                        notes = notes.trim(),
                        category = category,
                        isFavorite = isFavorite
                    )
                )
            },
            enabled = title.isNotBlank() && password.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text("حفظ في الخزنة المشفرة")
        }
    }
}
