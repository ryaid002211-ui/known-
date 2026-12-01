package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.*
import com.example.ui.AppUiState
import com.example.ui.LedgerViewModel
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExecutiveGradientBanner
import com.example.ui.components.SectionHeaderRow
import com.example.ui.theme.LocalLedgerColors
import com.example.util.PrintShareHelper
import kotlin.math.abs

@Composable
fun CashboxesScreen(
    uiState: AppUiState,
    viewModel: LedgerViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showNewCashboxDialog by remember { mutableStateOf(false) }
    var activeTxMode by remember { mutableStateOf<CashboxTxType?>(null) }

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showNewCashboxDialog = true },
                icon = { Icon(Icons.Default.AddBusiness, contentDescription = null) },
                text = { Text("صندوق جديد") }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 88.dp)
        ) {
            item {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("الصناديق والمراقب والتحويلات", style = MaterialTheme.typography.headlineSmall)
                    IconButton(onClick = {
                        val lines = uiState.cashboxTxs.take(25).map { tx ->
                            "${AccountingEngine.formatDate(tx.timestamp)} | ${tx.txType.labelAr} | ${AccountingEngine.formatAmount(tx.amount)} ${tx.currencyCode} | ${tx.note}"
                        }
                        PrintShareHelper.exportAndShareStatementPdf(
                            context, "كشف حركة الصناديق", "ملخص الحركات والصرافة", lines, uiState.settings
                        )
                    }) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = "طباعة كشف الصندوق")
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(
                        onClick = { activeTxMode = CashboxTxType.RECEIPT },
                        label = { Text("سند قبض") },
                        leadingIcon = { Icon(Icons.Default.ArrowDownward, null, modifier = Modifier.size(18.dp)) }
                    )
                    AssistChip(
                        onClick = { activeTxMode = CashboxTxType.DISBURSE },
                        label = { Text("سند صرف") },
                        leadingIcon = { Icon(Icons.Default.ArrowUpward, null, modifier = Modifier.size(18.dp)) }
                    )
                    AssistChip(
                        onClick = { activeTxMode = CashboxTxType.TRANSFER },
                        label = { Text("ترحيل / حوالة") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.CompareArrows, null, modifier = Modifier.size(18.dp)) }
                    )
                    AssistChip(
                        onClick = { activeTxMode = CashboxTxType.FX_EXCHANGE },
                        label = { Text("صرافة عملات") },
                        leadingIcon = { Icon(Icons.Default.CurrencyExchange, null, modifier = Modifier.size(18.dp)) }
                    )
                }
            }

            if (uiState.cashboxes.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.AccountBalanceWallet,
                        title = "لا توجد صناديق بعد",
                        description = "أنشئ صندوقاً لتتبع القبض والصرف والحوالات وفروق الصرف.",
                        actionText = "إضافة صندوق",
                        onAction = { showNewCashboxDialog = true }
                    )
                }
            } else {
                items(uiState.cashboxes, key = { it.id }) { cb ->
                    val balances = remember(cb.id, uiState.cashboxTxs) {
                        AccountingEngine.computeCashboxBalance(cb.id, uiState.cashboxTxs)
                    }
                    Card(shape = RoundedCornerShape(18.dp)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text(cb.name, style = MaterialTheme.typography.titleMedium)
                                        if (cb.notes.isNotBlank()) {
                                            Text(cb.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                    Text(cb.currencyCode, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            if (balances.isEmpty()) {
                                Text("الرصيد: 0.00 ${cb.currencyCode}", style = MaterialTheme.typography.titleSmall)
                            } else {
                                balances.forEach { (cur, bal) ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("رصيد $cur", style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            AccountingEngine.formatAmount(bal),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (bal >= 0) LocalLedgerColors.current.pay else LocalLedgerColors.current.debt
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { SectionHeaderRow("سجل حركات الصناديق", "${uiState.cashboxTxs.size} حركة") }

            items(uiState.cashboxTxs, key = { it.id }) { tx ->
                val isPositive = tx.txType == CashboxTxType.RECEIPT || (tx.txType == CashboxTxType.FX_DIFF && tx.amount >= 0)
                val boxName = uiState.cashboxes.find { it.id == tx.cashboxId }?.name ?: ""
                Card(shape = RoundedCornerShape(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(tx.txType.labelAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (tx.isAutoFx) {
                                    Surface(shape = RoundedCornerShape(6.dp), color = LocalLedgerColors.current.goldContainer) {
                                        Text("fx تلقائي", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                    }
                                }
                            }
                            Text(
                                "$boxName • ${tx.note.ifBlank { AccountingEngine.formatDateTime(tx.timestamp) }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${AccountingEngine.formatAmount(abs(tx.amount))} ${tx.currencyCode}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isPositive) LocalLedgerColors.current.pay else LocalLedgerColors.current.debt
                            )
                            if (!tx.isAutoFx) {
                                IconButton(onClick = { viewModel.deleteCashboxTx(tx.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "حذف")
                                }
                            } else {
                                Icon(Icons.Default.Lock, contentDescription = "سجل آلي محمي", modifier = Modifier.padding(8.dp).size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewCashboxDialog) {
        var name by remember { mutableStateOf("") }
        var currency by remember { mutableStateOf(uiState.dashboard.defaultCurrencyCode) }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewCashboxDialog = false },
            title = { Text("صندوق جديد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم الصندوق") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        uiState.currencies.forEach { c ->
                            FilterChip(selected = currency == c.code, onClick = { currency = c.code }, label = { Text(c.code) })
                        }
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveCashbox(CashboxModel("", name, currency, notes))
                    showNewCashboxDialog = false
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showNewCashboxDialog = false }) { Text("إلغاء") } }
        )
    }

    activeTxMode?.let { mode ->
        CashboxTxDialog(
            mode = mode,
            cashboxes = uiState.cashboxes,
            currencies = uiState.currencies,
            onDismiss = { activeTxMode = null },
            onSave = { tx ->
                viewModel.saveCashboxTx(tx)
                activeTxMode = null
            }
        )
    }
}

@Composable
private fun CashboxTxDialog(
    mode: CashboxTxType,
    cashboxes: List<CashboxModel>,
    currencies: List<CurrencyItem>,
    onDismiss: () -> Unit,
    onSave: (CashboxTxModel) -> Unit
) {
    var srcId by remember { mutableStateOf(cashboxes.firstOrNull()?.id ?: "") }
    var dstId by remember { mutableStateOf(cashboxes.getOrNull(1)?.id ?: cashboxes.firstOrNull()?.id ?: "") }
    var currency by remember { mutableStateOf(currencies.find { it.code == "SAR" }?.code ?: currencies.firstOrNull()?.code ?: "YER") }
    var amountText by remember { mutableStateOf("") }
    var buyRateText by remember { mutableStateOf((currencies.find { it.code == currency }?.buyRate ?: 1.0).toString()) }
    var sellRateText by remember { mutableStateOf((currencies.find { it.code == currency }?.sellRate ?: 1.0).toString()) }
    var commissionText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val amount = amountText.toDoubleOrNull() ?: 0.0
    val buyRate = buyRateText.toDoubleOrNull() ?: 1.0
    val sellRate = sellRateText.toDoubleOrNull() ?: 1.0
    val fxResult = remember(amount, buyRate, sellRate) {
        AccountingEngine.computeFxDiff(amount, buyRate, sellRate)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(mode.labelAr) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("الصندوق", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    cashboxes.forEach { cb ->
                        FilterChip(selected = srcId == cb.id, onClick = { srcId = cb.id }, label = { Text(cb.name) })
                    }
                }
                if (mode == CashboxTxType.TRANSFER || mode == CashboxTxType.FX_EXCHANGE) {
                    Text("إلى صندوق", style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        cashboxes.forEach { cb ->
                            FilterChip(selected = dstId == cb.id, onClick = { dstId = cb.id }, label = { Text(cb.name) })
                        }
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    currencies.forEach { c ->
                        FilterChip(
                            selected = currency == c.code,
                            onClick = {
                                currency = c.code
                                buyRateText = c.buyRate.toString()
                                sellRateText = c.sellRate.toString()
                            },
                            label = { Text(c.code) }
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("المبلغ ($currency)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (mode == CashboxTxType.FX_EXCHANGE) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = buyRateText,
                            onValueChange = { buyRateText = it },
                            label = { Text("سعر الشراء") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = sellRateText,
                            onValueChange = { sellRateText = it },
                            label = { Text("سعر البيع") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "فرق الصرف المتوقع: ${AccountingEngine.formatAmount(fxResult.fxDiff)} (${if (fxResult.fxDiff >= 0) "ربح" else "خسارة"})",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                if (mode == CashboxTxType.TRANSFER) {
                    OutlinedTextField(
                        value = commissionText,
                        onValueChange = { commissionText = it },
                        label = { Text("عمولة الحوالة") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("البيان") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        CashboxTxModel(
                            id = "",
                            cashboxId = srcId,
                            targetCashboxId = if (mode == CashboxTxType.TRANSFER || mode == CashboxTxType.FX_EXCHANGE) dstId else null,
                            txType = mode,
                            amount = amount,
                            currencyCode = currency,
                            buyRate = buyRate,
                            sellRate = sellRate,
                            commission = commissionText.toDoubleOrNull() ?: 0.0,
                            note = note.trim()
                        )
                    )
                },
                enabled = cashboxes.isNotEmpty()
            ) { Text("تسجيل") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
fun PurchasesScreen(
    uiState: AppUiState,
    viewModel: LedgerViewModel,
    modifier: Modifier = Modifier
) {
    var subTab by remember { mutableIntStateOf(0) } // 0: تحويل الشراء، 1: الكشف السنوي، 2: حوالات المبيعات، 3: أرباح البائع والمورد
    var showAddPurchaseDialog by remember { mutableStateOf(false) }

    val annual = remember(uiState.purchaseWeeks) {
        AccountingEngine.computeAnnualPurchaseSummary(uiState.purchaseWeeks)
    }

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddPurchaseDialog = true },
                icon = { Icon(Icons.Default.AddShoppingCart, contentDescription = null) },
                text = { Text("أسبوع شراء") },
                modifier = Modifier.testTag("add_purchase_fab")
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
            Spacer(Modifier.height(4.dp))
            Text("الصفحات الشرائية والكشف السنوي", style = MaterialTheme.typography.headlineSmall)

            ExecutiveGradientBanner {
                Text("صافي الكشف السنوي (${uiState.purchaseWeeks.size} أسبوع)", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
                Text(
                    "${AccountingEngine.formatAmount(abs(annual.netAnnualProfitLoss))} (${if (annual.netAnnualProfitLoss >= 0) "صافي ربح" else "صافي خسارة"})",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("إجمالي الشراء والخرج: ${AccountingEngine.formatAmount(annual.totalPurchase + annual.totalExpense)}", color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodySmall)
                    Text("إجمالي البيع: ${AccountingEngine.formatAmount(annual.totalSales)}", color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodySmall)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("تحويل الشراء", "الكشف السنوي", "حوالات المبيعات", "أرباح البائع والمورد").forEachIndexed { idx, label ->
                    FilterChip(selected = subTab == idx, onClick = { subTab = idx }, label = { Text(label) })
                }
            }

            if (uiState.purchaseWeeks.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.ShoppingBag,
                    title = "لا توجد أسابيع شراء مسجلة",
                    description = "أضف أسبوع شراء ومصاريف مع مبيعات الأسبوع لحساب الفارق وتوزيع الأرباح تلقائياً.",
                    actionText = "إضافة أسبوع شراء",
                    onAction = { showAddPurchaseDialog = true }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(uiState.purchaseWeeks, key = { it.id }) { pw ->
                        val isProfit = pw.diffProfitLoss >= 0
                        val diffColor = if (isProfit) LocalLedgerColors.current.pay else LocalLedgerColors.current.debt
                        Card(shape = RoundedCornerShape(16.dp)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(pw.weekLabel, style = MaterialTheme.typography.titleMedium)
                                        Text(pw.dateLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (subTab != 3) {
                                        IconButton(onClick = { viewModel.deletePurchaseWeek(pw.id) }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف")
                                        }
                                    } else {
                                        Surface(shape = RoundedCornerShape(8.dp), color = LocalLedgerColors.current.goldContainer) {
                                            Text("توليد آلي", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                        }
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                when (subTab) {
                                    0, 1 -> {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("الشراء + الخرج: ${AccountingEngine.formatAmount(pw.totalPurchaseWithExpense)}", style = MaterialTheme.typography.bodySmall)
                                            Text("البيع: ${AccountingEngine.formatAmount(pw.weeklySalesAmount)}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        Text(
                                            text = "الفارق: ${AccountingEngine.formatAmount(abs(pw.diffProfitLoss))} (${if (isProfit) "ربح" else "خسارة"})",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = diffColor
                                        )
                                    }
                                    2 -> {
                                        Text("حوالة مبيعات الأسبوع: ${AccountingEngine.formatAmount(pw.weeklySalesAmount)}", style = MaterialTheme.typography.titleMedium)
                                        if (pw.notes.isNotBlank()) Text(pw.notes, style = MaterialTheme.typography.bodySmall)
                                    }
                                    else -> {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("حصة البائع (${pw.sellerSharePercent.toInt()}%): ${AccountingEngine.formatAmount(pw.sellerProfitShare)}", color = diffColor, fontWeight = FontWeight.Bold)
                                            Text("حصة المورد: ${AccountingEngine.formatAmount(pw.supplierProfitShare)}", color = diffColor, fontWeight = FontWeight.Bold)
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

    if (showAddPurchaseDialog) {
        var weekLabel by remember { mutableStateOf("") }
        var purchaseText by remember { mutableStateOf("") }
        var expenseText by remember { mutableStateOf("") }
        var salesText by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddPurchaseDialog = false },
            title = { Text("إضافة أسبوع شراء") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = weekLabel, onValueChange = { weekLabel = it }, label = { Text("اسم الأسبوع") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = purchaseText, onValueChange = { purchaseText = it }, label = { Text("قيمة الشراء") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = expenseText, onValueChange = { expenseText = it }, label = { Text("المصاريف / الخرج") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = salesText, onValueChange = { salesText = it }, label = { Text("مبيعات الأسبوع") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.savePurchaseWeek(
                        PurchaseWeekModel(
                            id = "",
                            weekLabel = weekLabel,
                            dateLabel = AccountingEngine.formatDate(System.currentTimeMillis()),
                            purchaseAmount = purchaseText.toDoubleOrNull() ?: 0.0,
                            expenseAmount = expenseText.toDoubleOrNull() ?: 0.0,
                            weeklySalesAmount = salesText.toDoubleOrNull() ?: 0.0,
                            notes = notes.trim()
                        )
                    )
                    showAddPurchaseDialog = false
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showAddPurchaseDialog = false }) { Text("إلغاء") } }
        )
    }
}
