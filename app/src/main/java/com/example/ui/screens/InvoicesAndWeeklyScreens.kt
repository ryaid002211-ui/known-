package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.example.ui.components.*
import com.example.ui.theme.LocalLedgerColors
import com.example.util.PrintShareHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoicesHubScreen(
    uiState: AppUiState,
    viewModel: LedgerViewModel,
    onEditInvoice: (String?) -> Unit,
    onOpenWeeklyFilter: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Daily Invoices, 1 = Weekly Filters
    var showNewFilterDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    if (selectedTab == 0) onEditInvoice(null)
                    else showNewFilterDialog = true
                },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(if (selectedTab == 0) "فاتورة يومية" else "فلتر أسبوعي") },
                modifier = Modifier.testTag("invoices_fab")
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
            Text("الفواتير التفصيلية والفلتر الأسبوعي", style = MaterialTheme.typography.headlineSmall)

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) { Text("الفواتير اليومية (${uiState.invoices.size})") }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) { Text("الفلتر الأسبوعي (${uiState.weeklyFilters.size})") }
            }

            if (selectedTab == 0) {
                if (uiState.invoices.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Default.Receipt,
                        title = "لا توجد فواتير يومية",
                        description = "سجل فاتورة البياع اليومية لحساب الكميات والمبيعات والنقد والعملات وترحيلها تلقائياً للأسبوع.",
                        actionText = "إنشاء فاتورة يومية",
                        onAction = { onEditInvoice(null) }
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 88.dp)
                    ) {
                        items(uiState.invoices, key = { it.id }) { inv ->
                            val summary = remember(inv) { AccountingEngine.recalcInvoice(inv) }
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onEditInvoice(inv.id) }
                                    .testTag("invoice_card_${inv.id}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(inv.sellerName, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${inv.dateLabel} • جدول ${inv.tableNumber.ifBlank { "-" }} • ${inv.weekLocation.ifBlank { "عام" }}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { viewModel.deleteInvoiceToTrash(inv.id) }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف الفاتورة")
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        MiniMetric("المتبقي كمية", AccountingEngine.formatAmount(summary.remainingQty))
                                        MiniMetric("النقد بعد الخارج", AccountingEngine.formatAmount(summary.cashAfterOut))
                                        MiniMetric("الرصيد النقدي", AccountingEngine.formatAmount(summary.netCashBalance))
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (uiState.weeklyFilters.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Default.DateRange,
                        title = "لا توجد فلاتر أسبوعية",
                        description = "أنشئ فلتر أسبوع لربط الفواتير اليومية به واستعراض جداول الكميات والمبيعات والعملات.",
                        actionText = "إنشاء فلتر أسبوعي",
                        onAction = { showNewFilterDialog = true }
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 88.dp)
                    ) {
                        items(uiState.weeklyFilters, key = { it.id }) { wf ->
                            val totalSales = wf.rows.sumOf { it.saleGross }
                            val totalNet = wf.rows.sumOf { it.cashNet }
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenWeeklyFilter(wf.id) }
                                    .testTag("weekly_filter_card_${wf.id}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(wf.name, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${AccountingEngine.formatDate(wf.startDateMillis)} إلى ${AccountingEngine.formatDate(wf.endDateMillis)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row {
                                            IconButton(onClick = { viewModel.rebuildWeeklyFilter(wf.folderId) }) {
                                                Icon(Icons.Default.Refresh, contentDescription = "إعادة البناء")
                                            }
                                            IconButton(onClick = { viewModel.deleteWeeklyFilter(wf.id) }) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "حذف")
                                            }
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        MiniMetric("عدد الأيام", "${wf.rows.size}")
                                        MiniMetric("إجمالي البيع", AccountingEngine.formatAmount(totalSales))
                                        MiniMetric("النقد بعد الخارج", AccountingEngine.formatAmount(totalNet))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewFilterDialog) {
        NewWeeklyFilterDialog(
            folders = uiState.folders,
            onDismiss = { showNewFilterDialog = false },
            onSave = { wf ->
                viewModel.saveWeeklyFilter(wf)
                showNewFilterDialog = false
            }
        )
    }
}

@Composable
private fun MiniMetric(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceEditorScreen(
    invoiceId: String?,
    uiState: AppUiState,
    viewModel: LedgerViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val existing = remember(invoiceId, uiState.invoices) {
        uiState.invoices.find { it.id == invoiceId }
    }
    val defaultFolderId = existing?.folderId ?: uiState.folders.firstOrNull()?.id ?: "fld_wholesale"

    var folderId by remember { mutableStateOf(defaultFolderId) }
    var weeklyFilterId by remember { mutableStateOf(existing?.weeklyFilterId ?: uiState.weeklyFilters.firstOrNull()?.id) }
    var dateMillis by remember { mutableStateOf(existing?.dateMillis ?: System.currentTimeMillis()) }
    var dateLabel by remember { mutableStateOf(existing?.dateLabel ?: AccountingEngine.formatDate(System.currentTimeMillis())) }
    var sellerName by remember { mutableStateOf(existing?.sellerName ?: "") }
    var tableNumber by remember { mutableStateOf(existing?.tableNumber ?: "") }
    var enteredQtyText by remember { mutableStateOf(existing?.enteredQty?.takeIf { it > 0 }?.toString() ?: "") }
    var salesColumnsCount by remember { mutableIntStateOf(existing?.salesColumnsCount ?: 2) }
    var photoUri by remember { mutableStateOf(existing?.photoUri) }

    var salesRows by remember {
        mutableStateOf(
            existing?.salesRows?.ifEmpty { listOf(SalesRow("sr_${System.currentTimeMillis()}")) }
                ?: listOf(SalesRow("sr_${System.currentTimeMillis()}"))
        )
    }
    var debtRows by remember { mutableStateOf(existing?.debtRows ?: emptyList()) }
    var outQtyRows by remember { mutableStateOf(existing?.outQtyRows ?: emptyList()) }
    var receivedRows by remember { mutableStateOf(existing?.receivedRows ?: emptyList()) }
    var outCashRows by remember { mutableStateOf(existing?.outCashRows ?: emptyList()) }
    var withdrawRows by remember { mutableStateOf(existing?.withdrawRows ?: emptyList()) }
    var weeklyRows by remember { mutableStateOf(existing?.weeklyRows ?: emptyList()) }
    var currencyRows by remember {
        mutableStateOf(
            existing?.currencyRows?.ifEmpty {
                listOf(
                    InvoiceCurrencyRow("cr_sar", "SAR", "ريال سعودي", 0.0, 140.0),
                    InvoiceCurrencyRow("cr_yer", "YER", "ريال يمني", 0.0, 1.0)
                )
            } ?: listOf(
                InvoiceCurrencyRow("cr_sar", "SAR", "ريال سعودي", 0.0, 140.0),
                InvoiceCurrencyRow("cr_yer", "YER", "ريال يمني", 0.0, 1.0)
            )
        )
    }

    var sectionTab by remember { mutableIntStateOf(0) } // 0: عام، 1: مبيعات، 2: ديون وخرج، 3: نقديات، 4: عملات
    var showImportTextDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let { photoUri = it.toString() } }

    val currentDraft = remember(
        folderId, weeklyFilterId, dateMillis, dateLabel, sellerName, tableNumber,
        enteredQtyText, salesColumnsCount, photoUri, salesRows, debtRows, outQtyRows,
        receivedRows, outCashRows, withdrawRows, weeklyRows, currencyRows
    ) {
        val wfName = uiState.weeklyFilters.find { it.id == weeklyFilterId }?.name ?: ""
        DailyInvoiceModel(
            id = existing?.id ?: "",
            folderId = folderId,
            weeklyFilterId = weeklyFilterId,
            dateMillis = dateMillis,
            dateLabel = dateLabel,
            sellerName = sellerName,
            tableNumber = tableNumber,
            weekLocation = wfName,
            enteredQty = enteredQtyText.toDoubleOrNull() ?: 0.0,
            salesColumnsCount = salesColumnsCount,
            photoUri = photoUri,
            salesRows = salesRows,
            debtRows = debtRows,
            outQtyRows = outQtyRows,
            receivedRows = receivedRows,
            outCashRows = outCashRows,
            withdrawRows = withdrawRows,
            weeklyRows = weeklyRows,
            currencyRows = currencyRows
        )
    }

    val summary = remember(currentDraft) { AccountingEngine.recalcInvoice(currentDraft) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "فاتورة تفصيلية جديدة" else "تعديل فاتورة") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(onClick = { showImportTextDialog = true }) {
                        Icon(Icons.Default.DocumentScanner, contentDescription = "استيراد نص")
                    }
                    IconButton(onClick = {
                        val lines = listOf(
                            "البياع: ${currentDraft.sellerName} | التاريخ: ${currentDraft.dateLabel}",
                            "الكمية المدخلة: ${AccountingEngine.formatAmount(summary.enteredQty)} | المتبقي: ${AccountingEngine.formatAmount(summary.remainingQty)}",
                            "إجمالي البيع: ${AccountingEngine.formatAmount(summary.totalSalesAmount)}",
                            "الخارج النقدي: ${AccountingEngine.formatAmount(summary.totalOutCash)}",
                            "النقد بعد الخارج: ${AccountingEngine.formatAmount(summary.cashAfterOut)}",
                            "المقبوض: ${AccountingEngine.formatAmount(summary.totalReceived)} | السحب: ${AccountingEngine.formatAmount(summary.totalWithdraw)}",
                            "الرصيد النقدي النهائي: ${AccountingEngine.formatAmount(summary.netCashBalance)}",
                            "إجمالي العملات المحولة: ${AccountingEngine.formatAmount(summary.totalConvertedCurrencies)}"
                        )
                        PrintShareHelper.exportAndShareStatementPdf(
                            context,
                            "فاتورة يومية - ${currentDraft.sellerName}",
                            "تاريخ: ${currentDraft.dateLabel}",
                            lines,
                            uiState.settings
                        )
                    }) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = "تصدير PDF")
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
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("الرصيد النقدي", style = MaterialTheme.typography.labelSmall)
                        Text(
                            AccountingEngine.formatAmount(summary.netCashBalance),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Button(
                        onClick = { viewModel.saveInvoice(currentDraft, onSuccess = onBack) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("save_invoice_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("حفظ وترحيل")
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
            // Live Summary Banner
            ExecutiveGradientBanner {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("الكمية المتبقية", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                        Text(AccountingEngine.formatAmount(summary.remainingQty), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Column {
                        Text("إجمالي البيع", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                        Text(AccountingEngine.formatAmount(summary.totalSalesAmount), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Column {
                        Text("النقد بعد الخارج", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                        Text(AccountingEngine.formatAmount(summary.cashAfterOut), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }

            // Section Switcher Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("البيانات", "أعمدة المبيعات", "الديون والخرج", "النقديات", "العملات (${AccountingEngine.formatAmount(summary.totalConvertedCurrencies)})").forEachIndexed { i, title ->
                    FilterChip(
                        selected = sectionTab == i,
                        onClick = { sectionTab = i },
                        label = { Text(title) }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (sectionTab) {
                    0 -> {
                        OutlinedTextField(
                            value = sellerName,
                            onValueChange = { sellerName = it },
                            label = { Text("اسم البياع") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("invoice_seller_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = dateLabel,
                                onValueChange = { dateLabel = it },
                                label = { Text("التاريخ (YYYY-MM-DD)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = tableNumber,
                                onValueChange = { tableNumber = it },
                                label = { Text("رقم الجدول") },
                                singleLine = true,
                                modifier = Modifier.weight(0.7f)
                            )
                        }
                        OutlinedTextField(
                            value = enteredQtyText,
                            onValueChange = { enteredQtyText = it },
                            label = { Text("إجمالي الكمية المدخلة") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("ربط بالفلتر الأسبوعي", style = MaterialTheme.typography.labelLarge)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = weeklyFilterId == null,
                                onClick = { weeklyFilterId = null },
                                label = { Text("بدون ربط أسبوعي") }
                            )
                            uiState.weeklyFilters.forEach { wf ->
                                FilterChip(
                                    selected = weeklyFilterId == wf.id,
                                    onClick = { weeklyFilterId = wf.id; folderId = wf.folderId },
                                    label = { Text(wf.name) }
                                )
                            }
                        }

                        Text("عدد أعمدة المبيعات", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1, 2, 3).forEach { count ->
                                FilterChip(
                                    selected = salesColumnsCount == count,
                                    onClick = { salesColumnsCount = count },
                                    label = { Text("$count عمود") }
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (photoUri == null) "إرفاق صورة البياع / الورقة" else "تم إرفاق صورة ✓")
                        }
                    }

                    1 -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("صفوف المبيعات ($salesColumnsCount أعمدة)", style = MaterialTheme.typography.titleMedium)
                            FilledTonalButton(onClick = {
                                salesRows = salesRows + SalesRow("sr_${System.currentTimeMillis()}")
                            }) {
                                Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                                Text("صف")
                            }
                        }
                        salesRows.forEachIndexed { idx, row ->
                            Card(shape = RoundedCornerShape(14.dp)) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("صف #${idx + 1}", style = MaterialTheme.typography.labelLarge)
                                        if (salesRows.size > 1) {
                                            IconButton(onClick = { salesRows = salesRows.filterNot { it.id == row.id } }, modifier = Modifier.size(32.dp)) {
                                                Icon(Icons.Default.Close, contentDescription = "حذف صف")
                                            }
                                        }
                                    }
                                    SalesPairInputs("عمود 1", row.s1n, row.s1m) { n, m ->
                                        salesRows = salesRows.map { if (it.id == row.id) it.copy(s1n = n, s1m = m) else it }
                                    }
                                    if (salesColumnsCount >= 2) {
                                        SalesPairInputs("عمود 2", row.s2n, row.s2m) { n, m ->
                                            salesRows = salesRows.map { if (it.id == row.id) it.copy(s2n = n, s2m = m) else it }
                                        }
                                    }
                                    if (salesColumnsCount >= 3) {
                                        SalesPairInputs("عمود 3", row.s3n, row.s3m) { n, m ->
                                            salesRows = salesRows.map { if (it.id == row.id) it.copy(s3n = n, s3m = m) else it }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        NamedQtyAmountSection(
                            title = "الديون / الآجل (المجموع: ${AccountingEngine.formatAmount(summary.totalDebtQty)} كمية)",
                            rows = debtRows,
                            onChange = { debtRows = it }
                        )
                        HorizontalDivider()
                        NamedQtyAmountSection(
                            title = "الخرج الكمّي (المجموع: ${AccountingEngine.formatAmount(summary.totalOutQty)} كمية)",
                            rows = outQtyRows,
                            onChange = { outQtyRows = it }
                        )
                    }

                    3 -> {
                        CashFlowSection("المقبوض (+ للنقد)", receivedRows) { receivedRows = it }
                        CashFlowSection("الخارج النقدي (- من البيع)", outCashRows) { outCashRows = it }
                        CashFlowSection("المبالغ الأسبوعية (+ للنقد)", weeklyRows) { weeklyRows = it }
                        CashFlowSection("السحب (- من النقد)", withdrawRows) { withdrawRows = it }
                    }

                    4 -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("تحويل العملات (الأساس: YER)", style = MaterialTheme.typography.titleMedium)
                            FilledTonalButton(onClick = {
                                currencyRows = currencyRows + InvoiceCurrencyRow("cr_${System.currentTimeMillis()}", "SAR", "ريال سعودي", 0.0, 140.0)
                            }) {
                                Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                                Text("عملة")
                            }
                        }
                        currencyRows.forEach { row ->
                            var amtStr by remember(row.id) { mutableStateOf(if (row.amount == 0.0) "" else row.amount.toString()) }
                            var rateStr by remember(row.id) { mutableStateOf(row.exchangeRate.toString()) }
                            Card(shape = RoundedCornerShape(14.dp)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf("YER" to 1.0, "SAR" to 140.0, "OMR" to 1360.0, "AED" to 143.0).forEach { (code, defRate) ->
                                                FilterChip(
                                                    selected = row.currencyCode == code,
                                                    onClick = {
                                                        rateStr = defRate.toString()
                                                        currencyRows = currencyRows.map {
                                                            if (it.id == row.id) it.copy(currencyCode = code, currencyName = code, exchangeRate = defRate)
                                                            else it
                                                        }
                                                    },
                                                    label = { Text(code) }
                                                )
                                            }
                                        }
                                        IconButton(onClick = { currencyRows = currencyRows.filterNot { it.id == row.id } }) {
                                            Icon(Icons.Default.Close, contentDescription = "حذف")
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = amtStr,
                                            onValueChange = {
                                                amtStr = it
                                                val v = it.toDoubleOrNull() ?: 0.0
                                                currencyRows = currencyRows.map { r -> if (r.id == row.id) r.copy(amount = v) else r }
                                            },
                                            label = { Text("المبلغ") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = rateStr,
                                            onValueChange = {
                                                rateStr = it
                                                val v = it.toDoubleOrNull() ?: 1.0
                                                currencyRows = currencyRows.map { r -> if (r.id == row.id) r.copy(exchangeRate = v) else r }
                                            },
                                            label = { Text("سعر الصرف") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Text(
                                        "المعادل باليمني: ${AccountingEngine.formatAmount(row.convertedAmount)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showImportTextDialog) {
        var rawText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportTextDialog = false },
            title = { Text("استيراد سريع من نص / مسح") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "أدخل سطوراً مثل:\nبيع 10 25000\nدين محمد 3 7500\nمقبوض 12000\nسحب 5000",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = rawText,
                        onValueChange = { rawText = it },
                        minLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsed = AccountingEngine.parseInvoiceTextLines(rawText)
                    if (parsed.salesRows.isNotEmpty()) salesRows = salesRows + parsed.salesRows
                    if (parsed.debtRows.isNotEmpty()) debtRows = debtRows + parsed.debtRows
                    if (parsed.outQtyRows.isNotEmpty()) outQtyRows = outQtyRows + parsed.outQtyRows
                    if (parsed.receivedRows.isNotEmpty()) receivedRows = receivedRows + parsed.receivedRows
                    if (parsed.outCashRows.isNotEmpty()) outCashRows = outCashRows + parsed.outCashRows
                    if (parsed.withdrawRows.isNotEmpty()) withdrawRows = withdrawRows + parsed.withdrawRows
                    showImportTextDialog = false
                }) { Text("تحليل وإضافة") }
            },
            dismissButton = { TextButton(onClick = { showImportTextDialog = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun SalesPairInputs(label: String, n: Double, m: Double, onUpdate: (Double, Double) -> Unit) {
    var nText by remember(label) { mutableStateOf(if (n == 0.0) "" else n.toString()) }
    var mText by remember(label) { mutableStateOf(if (m == 0.0) "" else m.toString()) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(48.dp))
        OutlinedTextField(
            value = nText,
            onValueChange = { nText = it; onUpdate(it.toDoubleOrNull() ?: 0.0, mText.toDoubleOrNull() ?: 0.0) },
            label = { Text("كمية") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = mText,
            onValueChange = { mText = it; onUpdate(nText.toDoubleOrNull() ?: 0.0, it.toDoubleOrNull() ?: 0.0) },
            label = { Text("مبلغ") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun NamedQtyAmountSection(
    title: String,
    rows: List<NamedQtyAmountRow>,
    onChange: (List<NamedQtyAmountRow>) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            FilledTonalButton(onClick = {
                onChange(rows + NamedQtyAmountRow("row_${System.currentTimeMillis()}"))
            }) { Text("+ إضافة") }
        }
        rows.forEach { row ->
            var label by remember(row.id) { mutableStateOf(row.label) }
            var qty by remember(row.id) { mutableStateOf(if (row.qty == 0.0) "" else row.qty.toString()) }
            var amt by remember(row.id) { mutableStateOf(if (row.amount == 0.0) "" else row.amount.toString()) }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it; onChange(rows.map { r -> if (r.id == row.id) r.copy(label = it) else r }) },
                    label = { Text("الاسم") },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f)
                )
                OutlinedTextField(
                    value = qty,
                    onValueChange = { qty = it; onChange(rows.map { r -> if (r.id == row.id) r.copy(qty = it.toDoubleOrNull() ?: 0.0) else r }) },
                    label = { Text("كمية") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
                OutlinedTextField(
                    value = amt,
                    onValueChange = { amt = it; onChange(rows.map { r -> if (r.id == row.id) r.copy(amount = it.toDoubleOrNull() ?: 0.0) else r }) },
                    label = { Text("مبلغ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.9f)
                )
                IconButton(onClick = { onChange(rows.filterNot { it.id == row.id }) }) {
                    Icon(Icons.Default.Close, contentDescription = "حذف")
                }
            }
        }
    }
}

@Composable
private fun CashFlowSection(
    title: String,
    rows: List<CashFlowRow>,
    onChange: (List<CashFlowRow>) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("$title (${AccountingEngine.formatAmount(rows.sumOf { it.amount })})", style = MaterialTheme.typography.titleSmall)
            TextButton(onClick = { onChange(rows + CashFlowRow("cf_${System.currentTimeMillis()}")) }) {
                Text("+ إضافة")
            }
        }
        rows.forEach { row ->
            var label by remember(row.id) { mutableStateOf(row.label) }
            var amt by remember(row.id) { mutableStateOf(if (row.amount == 0.0) "" else row.amount.toString()) }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it; onChange(rows.map { r -> if (r.id == row.id) r.copy(label = it) else r }) },
                    label = { Text("البيان") },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f)
                )
                OutlinedTextField(
                    value = amt,
                    onValueChange = { amt = it; onChange(rows.map { r -> if (r.id == row.id) r.copy(amount = it.toDoubleOrNull() ?: 0.0) else r }) },
                    label = { Text("المبلغ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onChange(rows.filterNot { it.id == row.id }) }) {
                    Icon(Icons.Default.Close, contentDescription = "حذف")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeeklyFilterDetailScreen(
    filterId: String,
    uiState: AppUiState,
    viewModel: LedgerViewModel,
    onBack: () -> Unit
) {
    val filter = uiState.weeklyFilters.find { it.id == filterId }
    var tableTab by remember { mutableIntStateOf(0) } // 0: الكميات، 1: المبيعات، 2: العملات

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(filter?.name ?: "الكشف الأسبوعي") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    filter?.let {
                        IconButton(onClick = { viewModel.rebuildWeeklyFilter(it.folderId) }) {
                            Icon(Icons.Default.Refresh, contentDescription = "إعادة بناء الجدول")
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("جدول الكميات", "جدول المبيعات", "جدول العملات").forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = tableTab == idx,
                        onClick = { tableTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, 3)
                    ) { Text(label, style = MaterialTheme.typography.labelSmall) }
                }
            }

            if (filter == null || filter.rows.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.TableChart,
                    title = "لا توجد فواتير مرحلة لهذا الأسبوع",
                    description = "عند حفظ فاتورة يومية مرتبطة بهذا الأسبوع، ستظهر بياناتها تلقائياً في الجداول الثلاثة."
                )
            } else {
                val hScroll = rememberScrollState()
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.horizontalScroll(hScroll).padding(12.dp)) {
                        when (tableTab) {
                            0 -> {
                                TableHeader(listOf("اليوم", "التاريخ", "البياع", "الكمية", "الكاش", "الدين", "الخرج"))
                                filter.rows.forEach { r ->
                                    TableRowCells(
                                        listOf(
                                            r.dayName, r.dateLabel, r.sellerName,
                                            AccountingEngine.formatAmount(r.qty),
                                            AccountingEngine.formatAmount(r.cashQty),
                                            AccountingEngine.formatAmount(r.debtQty),
                                            AccountingEngine.formatAmount(r.expenseQty)
                                        )
                                    )
                                }
                                TableTotalRow(
                                    listOf(
                                        "الإجمالي", "${filter.rows.size} يوم", "-",
                                        AccountingEngine.formatAmount(filter.rows.sumOf { it.qty }),
                                        AccountingEngine.formatAmount(filter.rows.sumOf { it.cashQty }),
                                        AccountingEngine.formatAmount(filter.rows.sumOf { it.debtQty }),
                                        AccountingEngine.formatAmount(filter.rows.sumOf { it.expenseQty })
                                    )
                                )
                            }
                            1 -> {
                                TableHeader(listOf("اليوم", "إجمالي البيع", "الخارج", "صافي النقد", "المقبوض", "الأسبوعي", "السحب"))
                                filter.rows.forEach { r ->
                                    TableRowCells(
                                        listOf(
                                            r.dayName,
                                            AccountingEngine.formatAmount(r.saleGross),
                                            AccountingEngine.formatAmount(r.outAmt),
                                            AccountingEngine.formatAmount(r.cashNet),
                                            AccountingEngine.formatAmount(r.weeklyAmt),
                                            AccountingEngine.formatAmount(r.weeklySalesAmt),
                                            AccountingEngine.formatAmount(r.prevAmt)
                                        )
                                    )
                                }
                                TableTotalRow(
                                    listOf(
                                        "الإجمالي",
                                        AccountingEngine.formatAmount(filter.rows.sumOf { it.saleGross }),
                                        AccountingEngine.formatAmount(filter.rows.sumOf { it.outAmt }),
                                        AccountingEngine.formatAmount(filter.rows.sumOf { it.cashNet }),
                                        AccountingEngine.formatAmount(filter.rows.sumOf { it.weeklyAmt }),
                                        AccountingEngine.formatAmount(filter.rows.sumOf { it.weeklySalesAmt }),
                                        AccountingEngine.formatAmount(filter.rows.sumOf { it.prevAmt })
                                    )
                                )
                            }
                            else -> {
                                TableHeader(listOf("اليوم", "سعودي أصل", "سعودي صرف", "عماني أصل", "عماني صرف", "درهم أصل", "يمني"))
                                filter.rows.forEach { r ->
                                    TableRowCells(
                                        listOf(
                                            r.dayName,
                                            AccountingEngine.formatAmount(r.sarOriginal),
                                            AccountingEngine.formatAmount(r.sarConverted),
                                            AccountingEngine.formatAmount(r.omrOriginal),
                                            AccountingEngine.formatAmount(r.omrConverted),
                                            AccountingEngine.formatAmount(r.aedOriginal),
                                            AccountingEngine.formatAmount(r.yerConverted)
                                        )
                                    )
                                }
                                TableTotalRow(
                                    listOf(
                                        "الإجمالي",
                                        AccountingEngine.formatAmount(filter.rows.sumOf { it.sarOriginal }),
                                        AccountingEngine.formatAmount(filter.rows.sumOf { it.sarConverted }),
                                        AccountingEngine.formatAmount(filter.rows.sumOf { it.omrOriginal }),
                                        AccountingEngine.formatAmount(filter.rows.sumOf { it.omrConverted }),
                                        AccountingEngine.formatAmount(filter.rows.sumOf { it.aedOriginal }),
                                        AccountingEngine.formatAmount(filter.rows.sumOf { it.yerConverted })
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TableHeader(cells: List<String>) {
    Row(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp)
    ) {
        cells.forEach { c ->
            Text(
                text = c,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.width(88.dp)
            )
        }
    }
}

@Composable
private fun TableRowCells(cells: List<String>) {
    Row(modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)) {
        cells.forEach { c ->
            Text(text = c, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(88.dp))
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun TableTotalRow(cells: List<String>) {
    Row(
        modifier = Modifier
            .background(LocalLedgerColors.current.goldContainer, RoundedCornerShape(8.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp)
    ) {
        cells.forEach { c ->
            Text(
                text = c,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(88.dp)
            )
        }
    }
}

@Composable
private fun NewWeeklyFilterDialog(
    folders: List<FolderModel>,
    onDismiss: () -> Unit,
    onSave: (WeeklyFilterModel) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var folderId by remember { mutableStateOf(folders.firstOrNull()?.id ?: "fld_wholesale") }
    val now = System.currentTimeMillis()
    var daysBack by remember { mutableStateOf("7") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("فلتر أسبوعي جديد") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم الأسبوع / المكان") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = daysBack,
                    onValueChange = { daysBack = it },
                    label = { Text("نطاق الأيام (مثلاً 7)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val span = (daysBack.toLongOrNull() ?: 7L) * 86_400_000L
                onSave(
                    WeeklyFilterModel(
                        id = "",
                        folderId = folderId,
                        name = name,
                        startDateMillis = now - span,
                        endDateMillis = now + 86_400_000L * 2
                    )
                )
            }) { Text("إنشاء") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
