package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.*
import com.example.ui.AppUiState
import com.example.ui.LedgerViewModel
import com.example.ui.components.EmptyStateCard
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    uiState: AppUiState,
    viewModel: LedgerViewModel,
    onOpenTrash: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = uiState.settings

    var showProfileDialog by remember { mutableStateOf(false) }
    var showCurrenciesDialog by remember { mutableStateOf(false) }
    var showPrintDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showGuideDialog by remember { mutableStateOf(false) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.generateUnifiedBackup()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (!content.isNullOrBlank()) {
                viewModel.restoreBackupJson(content)
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp)
    ) {
        item {
            Text("الإعدادات والأدوات", style = MaterialTheme.typography.headlineSmall)
        }

        item {
            SettingsCardGroup("الهوية والمظهر") {
                SettingsRow(
                    icon = Icons.Default.Business,
                    title = "الملف الشخصي والترويسة",
                    subtitle = settings.companyName,
                    onClick = { showProfileDialog = true }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("المظهر", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("SYSTEM" to "تلقائي", "LIGHT" to "فاتح", "DARK" to "داكن").forEach { (mode, label) ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { viewModel.updateSettings { it.copy(themeMode = mode) } },
                                label = { Text(label) }
                            )
                        }
                    }
                    Text("حجم الخط", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1.0f to "عادي", 1.12f to "كبير", 1.24f to "كبير جداً").forEach { (scale, label) ->
                            FilterChip(
                                selected = kotlin.math.abs(settings.fontScale - scale) < 0.02f,
                                onClick = { viewModel.updateSettings { it.copy(fontScale = scale) } },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }

        item {
            SettingsCardGroup("النظام المالي والطباعة") {
                SettingsRow(
                    icon = Icons.Default.CurrencyExchange,
                    title = "إدارة العملات وأسعار الصرف",
                    subtitle = "${uiState.currencies.size} عملات معرفة",
                    onClick = { showCurrenciesDialog = true },
                    testTag = "settings_currencies_row"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    icon = Icons.Default.Print,
                    title = "إعدادات الطباعة والورق PDF",
                    subtitle = "${settings.paperSize} • ${if (settings.printColor == "COLOR") "ملون" else "أبيض وأسود"}",
                    onClick = { showPrintDialog = true }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    icon = Icons.Default.DeleteSweep,
                    title = "سلة المحذوفات",
                    subtitle = "${uiState.trashItems.size} عنصر محذوف قابل للاستعادة",
                    onClick = onOpenTrash,
                    testTag = "settings_trash_row"
                )
            }
        }

        item {
            SettingsCardGroup("النسخ الاحتياطي والأمان") {
                SettingsRow(
                    icon = Icons.Default.CloudDownload,
                    title = "تصدير نسخة احتياطية موحدة (JSON)",
                    subtitle = "تصدير شامل بصيغة smart-admin-unified-backup v2",
                    onClick = {
                        exportBackupLauncher.launch("al_idari_backup_${AccountingEngine.formatDate(System.currentTimeMillis())}.json")
                    },
                    testTag = "export_backup_row"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    icon = Icons.Default.RestorePage,
                    title = "استعادة نسخة احتياطية",
                    subtitle = "تحفظ لقطة أمان محلية قبل الاستبدال",
                    onClick = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                    testTag = "import_backup_row"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("قفل التطبيق برمز PIN", style = MaterialTheme.typography.titleSmall)
                            Text(if (settings.appPinEnabled) "مفعل" else "معطل", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { showPinDialog = true }) { Text("تعيين") }
                        Switch(
                            checked = settings.appPinEnabled,
                            onCheckedChange = { enabled -> viewModel.updateSettings { it.copy(appPinEnabled = enabled) } }
                        )
                    }
                }
            }
        }

        item {
            SettingsCardGroup("الدعم والمعلومات") {
                SettingsRow(
                    icon = Icons.Default.HelpOutline,
                    title = "الشرح والتعليمات ومعادلات النظام",
                    subtitle = "دليل الحسابات والعملات والفواتير والنسخ الاحتياطي",
                    onClick = { showGuideDialog = true }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    icon = Icons.Default.Info,
                    title = "حول التطبيق",
                    subtitle = "الإداري برو • نسخة Jetpack Compose v2.0",
                    onClick = { showGuideDialog = true }
                )
            }
        }
    }

    if (showProfileDialog) {
        var name by remember { mutableStateOf(settings.companyName) }
        var sub by remember { mutableStateOf(settings.headerSubtitle) }
        var spec by remember { mutableStateOf(settings.specialty) }
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text("الملف الشخصي والترويسة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم النشاط / المؤسسة") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sub, onValueChange = { sub = it }, label = { Text("سطر الترويسة") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = spec, onValueChange = { spec = it }, label = { Text("التخصص") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateSettings { it.copy(companyName = name, headerSubtitle = sub, specialty = spec) }
                    showProfileDialog = false
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showProfileDialog = false }) { Text("إلغاء") } }
        )
    }

    if (showPrintDialog) {
        var paper by remember { mutableStateOf(settings.paperSize) }
        var colorMode by remember { mutableStateOf(settings.printColor) }
        var showBal by remember { mutableStateOf(settings.showBalanceInPrint) }
        var sig by remember { mutableStateOf(settings.signatureText) }
        AlertDialog(
            onDismissRequest = { showPrintDialog = false },
            title = { Text("إعدادات الطباعة PDF") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("مقاس الورق", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("A4", "A3").forEach { p ->
                            FilterChip(selected = paper == p, onClick = { paper = p }, label = { Text(p) })
                        }
                    }
                    Text("نمط اللون", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("COLOR" to "ملون", "BW" to "أبيض وأسود").forEach { (k, l) ->
                            FilterChip(selected = colorMode == k, onClick = { colorMode = k }, label = { Text(l) })
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("إظهار الرصيد في الكشف")
                        Switch(checked = showBal, onCheckedChange = { showBal = it })
                    }
                    OutlinedTextField(value = sig, onValueChange = { sig = it }, label = { Text("نص التوقيع والختم") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateSettings {
                        it.copy(paperSize = paper, printColor = colorMode, showBalanceInPrint = showBal, signatureText = sig)
                    }
                    showPrintDialog = false
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showPrintDialog = false }) { Text("إلغاء") } }
        )
    }

    if (showCurrenciesDialog) {
        CurrenciesManagerDialog(
            currencies = uiState.currencies,
            onDismiss = { showCurrenciesDialog = false },
            onSaveCurrency = { viewModel.saveCurrency(it) },
            onDeleteCurrency = { viewModel.deleteCurrency(it) }
        )
    }

    if (showPinDialog) {
        var pinText by remember { mutableStateOf(settings.appPinCode) }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("تعيين رمز PIN") },
            text = {
                OutlinedTextField(
                    value = pinText,
                    onValueChange = { if (it.length <= 4) pinText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("رمز من 4 أرقام") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateSettings { it.copy(appPinCode = pinText, appPinEnabled = true) }
                        showPinDialog = false
                    },
                    enabled = pinText.length == 4
                ) { Text("حفظ وتفعيل") }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("إلغاء") } }
        )
    }

    if (showGuideDialog) {
        AlertDialog(
            onDismissRequest = { showGuideDialog = false },
            title = { Text("دليل المعادلات والعمل") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• رصيد الحساب = مجموع عليه - مجموع له (يفصل حسب كل عملة).", style = MaterialTheme.typography.bodySmall)
                    Text("• الكمية المتبقية = الكمية المدخلة - الكاش - الديون - الخرج.", style = MaterialTheme.typography.bodySmall)
                    Text("• النقد بعد الخارج = إجمالي البيع - الخارج النقدي.", style = MaterialTheme.typography.bodySmall)
                    Text("• الرصيد النقدي = النقد بعد الخارج + المقبوض + الأسبوعي - السحب.", style = MaterialTheme.typography.bodySmall)
                    Text("• فارق الربح/الخسارة = البيع - (الشراء + المصاريف).", style = MaterialTheme.typography.bodySmall)
                    Text("• السجلات الآلية (فرق الصرف وأرباح البائع/المورد) تعاد توليدها من المصدر لضمان الدقة.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { Button(onClick = { showGuideDialog = false }) { Text("حسناً") } }
        )
    }
}

@Composable
private fun SettingsCardGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.fillMaxWidth(), content = content)
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CurrenciesManagerDialog(
    currencies: List<CurrencyItem>,
    onDismiss: () -> Unit,
    onSaveCurrency: (CurrencyItem) -> Unit,
    onDeleteCurrency: (String) -> Unit
) {
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var symbol by remember { mutableStateOf("") }
    var sellRate by remember { mutableStateOf("1.0") }
    var buyRate by remember { mutableStateOf("1.0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إدارة العملات") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyColumn(modifier = Modifier.heightIn(max = 180.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(currencies, key = { it.code }) { c ->
                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("${c.name} (${c.code}) ${if (c.isDefault) "★ افتراضية" else ""}", style = MaterialTheme.typography.labelLarge)
                                    Text("بيع: ${c.sellRate} | شراء: ${c.buyRate}", style = MaterialTheme.typography.bodySmall)
                                }
                                Row {
                                    if (!c.isDefault) {
                                        TextButton(onClick = { onSaveCurrency(c.copy(isDefault = true)) }) { Text("افتراضية") }
                                        IconButton(onClick = { onDeleteCurrency(c.code) }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                HorizontalDivider()
                Text("إضافة / تحديث عملة", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("الرمز (USD)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = symbol, onValueChange = { symbol = it }, label = { Text("الاختصار ($)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم العملة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = sellRate, onValueChange = { sellRate = it }, label = { Text("سعر البيع") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = buyRate, onValueChange = { buyRate = it }, label = { Text("سعر الشراء") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Button(
                    onClick = {
                        onSaveCurrency(
                            CurrencyItem(
                                code = code,
                                name = name,
                                symbol = symbol.ifBlank { code },
                                sellRate = sellRate.toDoubleOrNull() ?: 1.0,
                                buyRate = buyRate.toDoubleOrNull() ?: 1.0
                            )
                        )
                        code = ""; name = ""; symbol = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("إضافة / حفظ العملة") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("إغلاق") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashBinScreen(
    uiState: AppUiState,
    viewModel: LedgerViewModel,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("سلة المحذوفات") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    if (uiState.trashItems.isNotEmpty()) {
                        TextButton(onClick = { viewModel.emptyTrash() }) {
                            Text("إفراغ السلة", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            if (uiState.trashItems.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.DeleteOutline,
                    title = "سلة المحذوفات فارغة",
                    description = "العناصر التي تقوم بحذفها من المجلدات والحسابات والسندات والفواتير تحفظ هنا مؤقتاً للاستعادة."
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(uiState.trashItems, key = { it.id }) { item ->
                        Card(shape = RoundedCornerShape(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${item.entityType.labelAr}: ${item.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("تاريخ الحذف: ${AccountingEngine.formatDateTime(item.deletedAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row {
                                    FilledTonalButton(onClick = { viewModel.restoreTrashItem(item.id) }) {
                                        Text("استعادة")
                                    }
                                    IconButton(onClick = { viewModel.permanentDeleteTrash(item.id) }) {
                                        Icon(Icons.Default.DeleteForever, contentDescription = "حذف نهائي", tint = MaterialTheme.colorScheme.error)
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
