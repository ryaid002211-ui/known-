package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.*
import com.example.ui.AppUiState
import com.example.ui.LedgerViewModel
import com.example.ui.components.*
import com.example.ui.theme.LocalLedgerColors
import com.example.util.PrintShareHelper
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountDetailScreen(
    accountId: String,
    uiState: AppUiState,
    viewModel: LedgerViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val account = uiState.accounts.find { it.id == accountId }
    val allVouchers = remember(uiState.vouchers, accountId) {
        uiState.vouchers.filter { it.accountId == accountId }
    }
    var selectedCurrency by remember { mutableStateOf<String?>(null) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showAddVoucherType by remember { mutableStateOf<VoucherType?>(null) }
    var showTargetAccountPicker by remember { mutableStateOf<String?>(null) } // "MOVE" or "COPY"
    var showShareMenu by remember { mutableStateOf(false) }

    val filteredVouchers = remember(allVouchers, selectedCurrency) {
        if (selectedCurrency == null) allVouchers
        else allVouchers.filter { it.currencyCode == selectedCurrency }
    }

    val runningRows = remember(filteredVouchers) {
        AccountingEngine.computeRunningVouchers(filteredVouchers)
    }

    val balancesByCurrency = remember(allVouchers) {
        AccountingEngine.computeBalancesByCurrency(allVouchers)
    }

    val defaultBalance = balancesByCurrency[uiState.dashboard.defaultCurrencyCode] ?: 0.0
    val overLimit = account != null && account.limitEnabled && defaultBalance > account.limitAmount

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(account?.name ?: "تفاصيل الحساب")
                        if (!account?.phone.isNullOrBlank()) {
                            Text(account?.phone ?: "", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (selectedIds.isNotEmpty()) selectedIds = emptySet() else onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    if (selectedIds.isNotEmpty()) {
                        IconButton(onClick = { showTargetAccountPicker = "MOVE" }) {
                            Icon(Icons.Default.DriveFileMove, contentDescription = "نقل المحدد")
                        }
                        IconButton(onClick = { showTargetAccountPicker = "COPY" }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "نسخ المحدد")
                        }
                        IconButton(onClick = {
                            viewModel.deleteVouchersToTrash(selectedIds)
                            selectedIds = emptySet()
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف للسلة")
                        }
                    } else {
                        Box {
                            IconButton(onClick = { showShareMenu = true }) {
                                Icon(Icons.Default.Share, contentDescription = "مشاركة وطباعة")
                            }
                            DropdownMenu(expanded = showShareMenu, onDismissRequest = { showShareMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text("مشاركة كشف PDF") },
                                    leadingIcon = { Icon(Icons.Default.PictureAsPdf, null) },
                                    onClick = {
                                        showShareMenu = false
                                        account?.let { acc ->
                                            val lines = runningRows.map { r ->
                                                "${AccountingEngine.formatDate(r.voucher.timestamp)} | ${r.voucher.type.labelAr} ${AccountingEngine.formatAmount(r.voucher.amount)} ${r.voucher.currencyCode} | رصيد: ${AccountingEngine.formatAmount(r.runningBalance)} | ${r.voucher.note}"
                                            }
                                            PrintShareHelper.exportAndShareStatementPdf(
                                                context,
                                                "كشف حساب: ${acc.name}",
                                                "العملة: ${selectedCurrency ?: "كل العملات"}",
                                                lines,
                                                uiState.settings
                                            )
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("إرسال عبر واتساب") },
                                    leadingIcon = { Icon(Icons.Default.Chat, null) },
                                    onClick = {
                                        showShareMenu = false
                                        account?.let { acc ->
                                            val msg = PrintShareHelper.buildAccountSummaryText(acc, runningRows, uiState.settings, selectedCurrency)
                                            PrintShareHelper.openWhatsApp(context, acc.phone, msg)
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("إرسال رسالة SMS") },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.Message, null) },
                                    onClick = {
                                        showShareMenu = false
                                        account?.let { acc ->
                                            val msg = PrintShareHelper.buildAccountSummaryText(acc, runningRows, uiState.settings, selectedCurrency)
                                            PrintShareHelper.openSms(context, acc.phone, msg)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 6.dp, shadowElevation = 8.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { showAddVoucherType = VoucherType.DEBT },
                        colors = ButtonDefaults.buttonColors(containerColor = LocalLedgerColors.current.debt),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("add_debt_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("سند عليه")
                    }
                    Button(
                        onClick = { showAddVoucherType = VoucherType.PAY },
                        colors = ButtonDefaults.buttonColors(containerColor = LocalLedgerColors.current.pay),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("add_pay_button")
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("سند له (سداد)")
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (overLimit) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = LocalLedgerColors.current.debtContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = LocalLedgerColors.current.debt)
                        Text(
                            "تنبيه: رصيد العميل تجاوز سقف المديونية (${AccountingEngine.formatAmount(account?.limitAmount ?: 0.0)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalLedgerColors.current.debt,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Multi-currency balances summary (never mixed blindly!)
            ExecutiveGradientBanner {
                Text("ملخص الأرصدة حسب العملة", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
                Spacer(Modifier.height(6.dp))
                if (balancesByCurrency.isEmpty()) {
                    Text("الحساب متعادل (0.00)", style = MaterialTheme.typography.titleLarge, color = Color.White)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        balancesByCurrency.forEach { (code, bal) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(code, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(
                                    "${AccountingEngine.formatAmount(abs(bal))} (${AccountingEngine.balanceStatusText(bal)})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Currency Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCurrency == null,
                    onClick = { selectedCurrency = null },
                    label = { Text("كل العملات") }
                )
                uiState.currencies.forEach { c ->
                    FilterChip(
                        selected = selectedCurrency == c.code,
                        onClick = { selectedCurrency = c.code },
                        label = { Text("${c.name} (${c.code})") }
                    )
                }
            }

            if (selectedIds.isNotEmpty()) {
                Text(
                    "تم تحديد ${selectedIds.size} سند — اختر نقل أو نسخ أو حذف من الشريط العلوي",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (runningRows.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.ReceiptLong,
                    title = "لا توجد سندات مسجلة",
                    description = "اضغط على «سند عليه» أو «سند له» بالأسفل لإضافة أول عملية مالية."
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(runningRows, key = { it.voucher.id }) { item ->
                        val v = item.voucher
                        val isSelected = v.id in selectedIds
                        val isDebt = v.type == VoucherType.DEBT
                        val accentColor = if (isDebt) LocalLedgerColors.current.debt else LocalLedgerColors.current.pay

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                else MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedIds = if (isSelected) selectedIds - v.id else selectedIds + v.id
                                }
                                .testTag("voucher_row_${v.id}")
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isDebt) LocalLedgerColors.current.debtContainer else LocalLedgerColors.current.payContainer
                                        ) {
                                            Text(
                                                text = v.type.labelAr,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = accentColor,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        Text(
                                            text = "${AccountingEngine.formatAmount(v.amount)} ${v.currencyCode}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = accentColor
                                        )
                                        if (v.linkedGroupId != null) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.CompareArrows,
                                                contentDescription = "قيد مترابط",
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = AccountingEngine.formatDateTime(v.timestamp),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (v.note.isNotBlank()) {
                                    Text(v.note, style = MaterialTheme.typography.bodyMedium)
                                }

                                if (!v.imageUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = Uri.parse(v.imageUri),
                                        contentDescription = "صورة السند",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(110.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "الرصيد الجاري: ${AccountingEngine.formatAmount(abs(item.runningBalance))} (${AccountingEngine.balanceStatusText(item.runningBalance)})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (isSelected) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = "محدد", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    showAddVoucherType?.let { vType ->
        AddVoucherDialog(
            accountId = accountId,
            voucherType = vType,
            currencies = uiState.currencies,
            defaultCurrency = selectedCurrency ?: uiState.dashboard.defaultCurrencyCode,
            existingVouchers = allVouchers,
            onDismiss = { showAddVoucherType = null },
            onSave = { voucher ->
                viewModel.saveVoucher(voucher)
                showAddVoucherType = null
            }
        )
    }

    showTargetAccountPicker?.let { mode ->
        val otherAccounts = uiState.accounts.filter { it.id != accountId }
        AlertDialog(
            onDismissRequest = { showTargetAccountPicker = null },
            title = { Text(if (mode == "MOVE") "نقل السندات إلى حساب" else "نسخ السندات إلى حساب") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                    items(otherAccounts, key = { it.id }) { target ->
                        ListItem(
                            headlineContent = { Text(target.name) },
                            supportingContent = { Text(target.phone) },
                            modifier = Modifier.clickable {
                                if (mode == "MOVE") viewModel.moveVouchers(selectedIds, target.id)
                                else viewModel.copyVouchers(selectedIds, target.id)
                                selectedIds = emptySet()
                                showTargetAccountPicker = null
                            }
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showTargetAccountPicker = null }) { Text("إلغاء") } }
        )
    }
}

@Composable
fun AddVoucherDialog(
    accountId: String,
    voucherType: VoucherType,
    currencies: List<CurrencyItem>,
    defaultCurrency: String,
    existingVouchers: List<VoucherModel>,
    onDismiss: () -> Unit,
    onSave: (VoucherModel) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf(defaultCurrency) }
    var note by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<String?>(null) }
    var showCalc by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let { photoUri = it.toString() } }

    val currentCurrencyBalance = remember(existingVouchers, currency) {
        AccountingEngine.computeAccountBalance(existingVouchers, currency)
    }
    val entered = amountText.toDoubleOrNull() ?: 0.0
    val previewBalance = currentCurrencyBalance + if (voucherType == VoucherType.DEBT) entered else -entered

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (voucherType == VoucherType.DEBT) "إضافة سند عليه (مديونية)" else "إضافة سند له (سداد)",
                color = if (voucherType == VoucherType.DEBT) LocalLedgerColors.current.debt else LocalLedgerColors.current.pay
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    currencies.forEach { c ->
                        FilterChip(
                            selected = currency == c.code,
                            onClick = { currency = c.code },
                            label = { Text(c.code) }
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("المبلغ ($currency)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    trailingIcon = {
                        IconButton(
                            onClick = { showCalc = true },
                            modifier = Modifier.testTag("open_voucher_calc")
                        ) {
                            Icon(Icons.Default.Calculate, contentDescription = "حاسبة")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("voucher_amount_input")
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "الرصيد بعد السند: ${AccountingEngine.formatAmount(abs(previewBalance))} $currency (${AccountingEngine.balanceStatusText(previewBalance)})",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("البيان / التفاصيل") },
                    modifier = Modifier.fillMaxWidth().testTag("voucher_note_input")
                )
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (photoUri == null) "إرفاق صورة سند (اختياري)" else "تم إرفاق صورة ✓")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    onSave(
                        VoucherModel(
                            id = "",
                            accountId = accountId,
                            type = voucherType,
                            amount = amt,
                            currencyCode = currency,
                            note = note.trim(),
                            imageUri = photoUri
                        )
                    )
                },
                modifier = Modifier.testTag("save_voucher_button")
            ) { Text("حفظ السند") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )

    if (showCalc) {
        VoucherCalculatorDialog(
            initialExpression = amountText,
            onDismiss = { showCalc = false },
            onUseResult = { res ->
                amountText = AccountingEngine.formatPrecise(res)
                showCalc = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivateAccountsScreen(
    uiState: AppUiState,
    viewModel: LedgerViewModel,
    onBack: () -> Unit,
    onOpenAccount: (String) -> Unit
) {
    val privateAccounts = remember(uiState.accounts) { uiState.accounts.filter { it.isPrivate } }
    val privateVouchers = remember(uiState.vouchers, privateAccounts) {
        val ids = privateAccounts.map { it.id }.toSet()
        uiState.vouchers.filter { it.accountId in ids }
    }

    var selectedCurrency by remember { mutableStateOf<String?>(null) }
    var dateRange by remember { mutableStateOf("ALL") } // ALL, TODAY, WEEK, MONTH
    var showNewPrivateDialog by remember { mutableStateOf(false) }
    var showTransferDialog by remember { mutableStateOf(false) }

    val now = System.currentTimeMillis()
    val filteredVouchers = remember(privateVouchers, selectedCurrency, dateRange) {
        privateVouchers.filter { v ->
            val curOk = selectedCurrency == null || v.currencyCode == selectedCurrency
            val dateOk = when (dateRange) {
                "TODAY" -> v.timestamp >= now - 86_400_000L
                "WEEK" -> v.timestamp >= now - 7 * 86_400_000L
                "MONTH" -> v.timestamp >= now - 30 * 86_400_000L
                else -> true
            }
            curOk && dateOk
        }
    }

    val groupedBalances = remember(filteredVouchers) {
        AccountingEngine.computeBalancesByCurrency(filteredVouchers)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("الحسابات الخاصة") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    if (privateAccounts.size >= 2) {
                        IconButton(onClick = { showTransferDialog = true }) {
                            Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = "تحويل بين حسابين")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showNewPrivateDialog = true },
                icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                text = { Text("حساب خاص") }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExecutiveGradientBanner {
                Text("ملخص الحسابات الخاصة (عملات منفصلة)", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
                Spacer(Modifier.height(6.dp))
                if (groupedBalances.isEmpty()) {
                    Text("لا توجد حركات ضمن الفلتر الحالي", style = MaterialTheme.typography.titleMedium, color = Color.White)
                } else {
                    groupedBalances.forEach { (cur, bal) ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(cur, color = Color.White, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${AccountingEngine.formatAmount(abs(bal))} (${AccountingEngine.balanceStatusText(bal)})",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }

            // Currency & Date Filter Chips
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = selectedCurrency == null, onClick = { selectedCurrency = null }, label = { Text("كل العملات") })
                uiState.currencies.forEach { c ->
                    FilterChip(selected = selectedCurrency == c.code, onClick = { selectedCurrency = c.code }, label = { Text(c.code) })
                }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ALL" to "كل التواريخ", "TODAY" to "اليوم", "WEEK" to "7 أيام", "MONTH" to "30 يوم").forEach { (k, label) ->
                    FilterChip(selected = dateRange == k, onClick = { dateRange = k }, label = { Text(label) })
                }
            }

            if (privateAccounts.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.VisibilityOff,
                    title = "لا توجد حسابات خاصة",
                    description = "أنشئ حساباً خاصاً مستقلاً عن دفتر العملاء الرئيسي.",
                    actionText = "إنشاء حساب خاص",
                    onAction = { showNewPrivateDialog = true }
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 88.dp)) {
                    items(privateAccounts, key = { it.id }) { acc ->
                        val accVouchers = filteredVouchers.filter { it.accountId == acc.id }
                        val codeToShow = selectedCurrency ?: uiState.dashboard.defaultCurrencyCode
                        val bal = AccountingEngine.computeAccountBalance(accVouchers, if (selectedCurrency != null) selectedCurrency else null)
                        AccountSummaryCard(
                            account = acc,
                            folderSubtitle = "دفتر خاص",
                            balance = bal,
                            currencySymbol = selectedCurrency ?: "",
                            onClick = { onOpenAccount(acc.id) }
                        )
                    }
                }
            }
        }
    }

    if (showNewPrivateDialog) {
        val privateFolderId = uiState.folders.firstOrNull()?.id ?: "fld_private_main"
        AccountEditorDialog(
            folderId = privateFolderId,
            initial = null,
            isPrivate = true,
            defaultSendMethod = uiState.settings.defaultSendMethod,
            defaultSendMode = uiState.settings.defaultSendMode,
            onDismiss = { showNewPrivateDialog = false },
            onSave = { acc ->
                viewModel.saveAccount(acc)
                showNewPrivateDialog = false
            }
        )
    }

    if (showTransferDialog) {
        DualEntryDialog(
            accounts = privateAccounts,
            currencies = uiState.currencies,
            defaultCurrency = uiState.dashboard.defaultCurrencyCode,
            onDismiss = { showTransferDialog = false },
            onConfirm = { src, dst, type, amt, cur, note ->
                viewModel.createDualEntry(src, dst, type, amt, cur, note)
                showTransferDialog = false
            }
        )
    }
}
