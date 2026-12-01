package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.*
import com.example.ui.AppUiState
import com.example.ui.LedgerViewModel
import com.example.ui.components.*
import com.example.ui.theme.LocalLedgerColors
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: AppUiState,
    viewModel: LedgerViewModel,
    onOpenFolder: (String) -> Unit,
    onOpenAccount: (String) -> Unit,
    onOpenStats: () -> Unit,
    onOpenPrivateAccounts: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var isGridView by remember { mutableStateOf(false) }
    var sortOption by remember { mutableStateOf("ORDER") }
    var showSortMenu by remember { mutableStateOf(false) }
    var showFolderDialog by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<FolderModel?>(null) }
    var showDualEntryDialog by remember { mutableStateOf(false) }

    val mainAccounts = remember(uiState.accounts) { uiState.accounts.filter { !it.isPrivate } }
    val defaultCode = uiState.dashboard.defaultCurrencyCode
    val defaultSymbol = uiState.dashboard.defaultCurrencySymbol

    val folderBalances = remember(uiState.folders, mainAccounts, uiState.vouchers, defaultCode) {
        uiState.folders.associate { folder ->
            val accIds = mainAccounts.filter { it.folderId == folder.id }.map { it.id }.toSet()
            val bal = AccountingEngine.computeAccountBalance(
                uiState.vouchers.filter { it.accountId in accIds },
                defaultCode
            )
            folder.id to bal
        }
    }

    val sortedFolders = remember(uiState.folders, sortOption, folderBalances) {
        when (sortOption) {
            "NAME" -> uiState.folders.sortedBy { it.name }
            "NEWEST" -> uiState.folders.sortedByDescending { it.createdAt }
            "BALANCE" -> uiState.folders.sortedByDescending { abs(folderBalances[it.id] ?: 0.0) }
            else -> uiState.folders.sortedBy { it.sortOrder }
        }
    }

    val searchResults = remember(searchQuery, mainAccounts, uiState.folders, uiState.vouchers) {
        if (searchQuery.isBlank()) emptyList()
        else {
            val q = searchQuery.trim()
            mainAccounts.filter {
                it.name.contains(q, ignoreCase = true) || it.phone.contains(q, ignoreCase = true)
            }.map { acc ->
                val folderName = uiState.folders.find { it.id == acc.folderId }?.name ?: "بدون مجلد"
                val bal = AccountingEngine.computeAccountBalance(
                    uiState.vouchers.filter { it.accountId == acc.id },
                    defaultCode
                )
                Triple(acc, folderName, bal)
            }
        }
    }

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingFolder = null
                    showFolderDialog = true
                },
                icon = { Icon(Icons.Default.CreateNewFolder, contentDescription = null) },
                text = { Text("مجلد جديد") },
                modifier = Modifier.testTag("add_folder_fab")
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
            // Executive Header Banner
            ExecutiveGradientBanner {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = uiState.settings.companyName,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "${uiState.dashboard.folderCount} مجلد • ${uiState.dashboard.accountCount} حساب",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = defaultCode,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "صافي الأرصدة (${AccountingEngine.balanceStatusText(uiState.dashboard.netBalanceDefault)})",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.8f)
                )
                Text(
                    text = "${AccountingEngine.formatAmount(abs(uiState.dashboard.netBalanceDefault))} $defaultSymbol",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("إجمالي عليه (ديون)", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                            Text(
                                "${AccountingEngine.formatAmount(uiState.dashboard.totalDebtsDefault)} $defaultSymbol",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFCDD2)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("إجمالي له (تسديدات)", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                            Text(
                                "${AccountingEngine.formatAmount(uiState.dashboard.totalPaysDefault)} $defaultSymbol",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFC8E6C9)
                            )
                        }
                    }
                }
            }

            // Quick Search
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("بحث سريع عن حساب أو رقم هاتف...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "بحث") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "مسح")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_search_input")
            )

            // Quick Actions Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = { showDualEntryDialog = true },
                    label = { Text("قيد بين حسابين") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("chip_dual_entry")
                )
                AssistChip(
                    onClick = onOpenStats,
                    label = { Text("الإحصائيات") },
                    leadingIcon = { Icon(Icons.Default.BarChart, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("chip_stats")
                )
                AssistChip(
                    onClick = onOpenPrivateAccounts,
                    label = { Text("الحسابات الخاصة") },
                    leadingIcon = { Icon(Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("chip_private_accounts")
                )
            }

            if (searchQuery.isNotBlank()) {
                SectionHeaderRow("نتائج البحث", "${searchResults.size} حساب مطابق")
                if (searchResults.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Default.SearchOff,
                        title = "لا توجد نتائج",
                        description = "لم يتم العثور على حساب يطابق \"$searchQuery\""
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 88.dp)
                    ) {
                        items(searchResults, key = { it.first.id }) { (acc, folderName, bal) ->
                            AccountSummaryCard(
                                account = acc,
                                folderSubtitle = folderName,
                                balance = bal,
                                currencySymbol = defaultSymbol,
                                onClick = { onOpenAccount(acc.id) }
                            )
                        }
                    }
                }
            } else {
                // Folders toolbar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("المجلدات (${sortedFolders.size})", style = MaterialTheme.typography.titleLarge)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box {
                            IconButton(onClick = { showSortMenu = true }) {
                                Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "ترتيب")
                            }
                            DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                                DropdownMenuItem(text = { Text("الترتيب الافتراضي") }, onClick = { sortOption = "ORDER"; showSortMenu = false })
                                DropdownMenuItem(text = { Text("حسب الاسم") }, onClick = { sortOption = "NAME"; showSortMenu = false })
                                DropdownMenuItem(text = { Text("الأحدث") }, onClick = { sortOption = "NEWEST"; showSortMenu = false })
                                DropdownMenuItem(text = { Text("أعلى رصيد") }, onClick = { sortOption = "BALANCE"; showSortMenu = false })
                            }
                        }
                        IconButton(onClick = { isGridView = !isGridView }) {
                            Icon(
                                if (isGridView) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                                contentDescription = "تبديل العرض"
                            )
                        }
                    }
                }

                if (sortedFolders.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Default.FolderOpen,
                        title = "لا توجد مجلدات بعد",
                        description = "أنشئ مجلدًا لتنظيم العملاء أو الموردين أو فواتير المبيعات.",
                        actionText = "إنشاء أول مجلد",
                        onAction = { showFolderDialog = true }
                    )
                } else if (isGridView) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 160.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 88.dp)
                    ) {
                        items(sortedFolders, key = { it.id }) { folder ->
                            val count = mainAccounts.count { it.folderId == folder.id }
                            val bal = folderBalances[folder.id] ?: 0.0
                            FolderCardItem(
                                folder = folder,
                                accountCount = count,
                                balance = bal,
                                currencySymbol = defaultSymbol,
                                onClick = { onOpenFolder(folder.id) },
                                onEdit = { editingFolder = folder; showFolderDialog = true },
                                onDelete = { viewModel.deleteFolderToTrash(folder.id) }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 88.dp)
                    ) {
                        items(sortedFolders, key = { it.id }) { folder ->
                            val count = mainAccounts.count { it.folderId == folder.id }
                            val bal = folderBalances[folder.id] ?: 0.0
                            FolderCardItem(
                                folder = folder,
                                accountCount = count,
                                balance = bal,
                                currencySymbol = defaultSymbol,
                                onClick = { onOpenFolder(folder.id) },
                                onEdit = { editingFolder = folder; showFolderDialog = true },
                                onDelete = { viewModel.deleteFolderToTrash(folder.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFolderDialog) {
        FolderEditorDialog(
            initial = editingFolder,
            onDismiss = { showFolderDialog = false },
            onSave = { name, note, kind ->
                viewModel.saveFolder(name, note, kind, editingFolder?.imageUri, editingFolder?.id)
                showFolderDialog = false
            }
        )
    }

    if (showDualEntryDialog) {
        DualEntryDialog(
            accounts = mainAccounts,
            currencies = uiState.currencies,
            defaultCurrency = defaultCode,
            onDismiss = { showDualEntryDialog = false },
            onConfirm = { srcId, dstId, type, amt, cur, note ->
                viewModel.createDualEntry(srcId, dstId, type, amt, cur, note)
                showDualEntryDialog = false
            }
        )
    }
}

@Composable
private fun FolderCardItem(
    folder: FolderModel,
    accountCount: Int,
    balance: Double,
    currencySymbol: String,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("folder_card_${folder.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (folder.kind == FolderKind.SALES_WEEKLY) Icons.Default.ReceiptLong else Icons.Default.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = folder.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (folder.note.isNotBlank()) folder.note else folder.kind.labelAr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "خيارات المجلد")
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("تعديل") },
                            leadingIcon = { Icon(Icons.Default.Edit, null) },
                            onClick = { menuExpanded = false; onEdit() }
                        )
                        DropdownMenuItem(
                            text = { Text("نقل إلى السلة") },
                            leadingIcon = { Icon(Icons.Default.DeleteOutline, null) },
                            onClick = { menuExpanded = false; onDelete() }
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$accountCount حساب",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                BalanceStatusPill(balance = balance, currencySymbol = currencySymbol)
            }
        }
    }
}

@Composable
fun AccountSummaryCard(
    account: AccountModel,
    folderSubtitle: String? = null,
    balance: Double,
    currencySymbol: String,
    onClick: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val overLimit = account.limitEnabled && balance > account.limitAmount
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("account_card_${account.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (overLimit) LocalLedgerColors.current.debtContainer else MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = account.name.take(1),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (overLimit) LocalLedgerColors.current.debt else MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(account.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val sub = buildString {
                        if (!folderSubtitle.isNullOrBlank()) append(folderSubtitle)
                        if (account.phone.isNotBlank()) {
                            if (isNotEmpty()) append(" • ")
                            append(account.phone)
                        }
                    }
                    if (sub.isNotBlank()) {
                        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (overLimit) {
                        Text(
                            "تجاوز سقف المديونية (${AccountingEngine.formatAmount(account.limitAmount)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = LocalLedgerColors.current.debt
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                BalanceStatusPill(balance = balance, currencySymbol = currencySymbol)
                if (onEdit != null && onDelete != null) {
                    Row {
                        IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.Edit, contentDescription = "تعديل", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderDetailScreen(
    folderId: String,
    uiState: AppUiState,
    viewModel: LedgerViewModel,
    onBack: () -> Unit,
    onOpenAccount: (String) -> Unit,
    onOpenInvoicesTab: () -> Unit
) {
    val folder = uiState.folders.find { it.id == folderId }
    val accounts = remember(uiState.accounts, folderId) {
        uiState.accounts.filter { it.folderId == folderId && !it.isPrivate }
    }
    val defaultCode = uiState.dashboard.defaultCurrencyCode
    val defaultSymbol = uiState.dashboard.defaultCurrencySymbol
    var showAccountDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<AccountModel?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(folder?.name ?: "تفاصيل المجلد") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    if (folder?.kind == FolderKind.SALES_WEEKLY) {
                        TextButton(onClick = onOpenInvoicesTab) {
                            Text("الفواتير")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editingAccount = null; showAccountDialog = true },
                icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                text = { Text("حساب جديد") },
                modifier = Modifier.testTag("add_account_fab")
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
            val totalFolderBal = remember(accounts, uiState.vouchers) {
                val ids = accounts.map { it.id }.toSet()
                AccountingEngine.computeAccountBalance(uiState.vouchers.filter { it.accountId in ids }, defaultCode)
            }
            ExecutiveGradientBanner {
                Text(folder?.kind?.labelAr ?: "", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.8f))
                Spacer(Modifier.height(4.dp))
                Text(
                    "صافي رصيد المجلد: ${AccountingEngine.formatAmount(abs(totalFolderBal))} $defaultSymbol (${AccountingEngine.balanceStatusText(totalFolderBal)})",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                if (!folder?.note.isNullOrBlank()) {
                    Text(folder?.note ?: "", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                }
            }

            if (accounts.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.GroupAdd,
                    title = "لا توجد حسابات في هذا المجلد",
                    description = "أضف عميلاً أو مورداً لبدء تسجيل سندات عليه وله.",
                    actionText = "إضافة حساب",
                    onAction = { showAccountDialog = true }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(accounts, key = { it.id }) { acc ->
                        val bal = AccountingEngine.computeAccountBalance(
                            uiState.vouchers.filter { it.accountId == acc.id },
                            defaultCode
                        )
                        AccountSummaryCard(
                            account = acc,
                            balance = bal,
                            currencySymbol = defaultSymbol,
                            onClick = { onOpenAccount(acc.id) },
                            onEdit = { editingAccount = acc; showAccountDialog = true },
                            onDelete = { viewModel.deleteAccountToTrash(acc.id) }
                        )
                    }
                }
            }
        }
    }

    if (showAccountDialog) {
        AccountEditorDialog(
            folderId = folderId,
            initial = editingAccount,
            isPrivate = false,
            defaultSendMethod = uiState.settings.defaultSendMethod,
            defaultSendMode = uiState.settings.defaultSendMode,
            onDismiss = { showAccountDialog = false },
            onSave = { acc ->
                viewModel.saveAccount(acc)
                showAccountDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    uiState: AppUiState,
    onBack: () -> Unit,
    onOpenAccount: (String) -> Unit
) {
    val debtColor = LocalLedgerColors.current.debt
    val payColor = LocalLedgerColors.current.pay
    val defaultCode = uiState.dashboard.defaultCurrencyCode
    val defaultSymbol = uiState.dashboard.defaultCurrencySymbol
    val mainAccounts = remember(uiState.accounts) { uiState.accounts.filter { !it.isPrivate } }

    val topAccounts = remember(mainAccounts, uiState.vouchers) {
        mainAccounts.map { acc ->
            acc to AccountingEngine.computeAccountBalance(uiState.vouchers.filter { it.accountId == acc.id }, defaultCode)
        }.sortedByDescending { abs(it.second) }.take(8)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("الإحصائيات العامة") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(shape = RoundedCornerShape(20.dp)) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("مقارنة الديون مقابل التسديدات ($defaultCode)", style = MaterialTheme.typography.titleMedium)
                        val debts = uiState.dashboard.totalDebtsDefault
                        val pays = uiState.dashboard.totalPaysDefault
                        val maxVal = maxOf(debts, pays, 1.0)

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                        ) {
                            val barWidth = size.width * 0.28f
                            val debtH = (debts / maxVal).toFloat() * (size.height - 24f)
                            val payH = (pays / maxVal).toFloat() * (size.height - 24f)

                            drawRect(
                                color = debtColor,
                                topLeft = Offset(size.width * 0.16f, size.height - debtH),
                                size = Size(barWidth, debtH)
                            )
                            drawRect(
                                color = payColor,
                                topLeft = Offset(size.width * 0.56f, size.height - payH),
                                size = Size(barWidth, payH)
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                            Text("عليه: ${AccountingEngine.formatAmount(debts)} $defaultSymbol", color = debtColor, fontWeight = FontWeight.Bold)
                            Text("له: ${AccountingEngine.formatAmount(pays)} $defaultSymbol", color = payColor, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            item {
                SectionHeaderRow("أعلى الحسابات حركةً ورصيداً")
            }
            items(topAccounts, key = { it.first.id }) { (acc, bal) ->
                AccountSummaryCard(
                    account = acc,
                    balance = bal,
                    currencySymbol = defaultSymbol,
                    onClick = { onOpenAccount(acc.id) }
                )
            }
        }
    }
}

@Composable
fun FolderEditorDialog(
    initial: FolderModel?,
    onDismiss: () -> Unit,
    onSave: (String, String, FolderKind) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    var kind by remember { mutableStateOf(initial?.kind ?: FolderKind.GENERAL) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "مجلد جديد" else "تعديل المجلد") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم المجلد") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("folder_name_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("ملاحظة (اختياري)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("نوع المجلد", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FolderKind.entries.forEach { k ->
                        FilterChip(
                            selected = kind == k,
                            onClick = { kind = k },
                            label = { Text(k.labelAr, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, note, kind) },
                modifier = Modifier.testTag("save_folder_button")
            ) { Text("حفظ") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountEditorDialog(
    folderId: String,
    initial: AccountModel?,
    isPrivate: Boolean,
    defaultSendMethod: SendMethod,
    defaultSendMode: SendMode,
    onDismiss: () -> Unit,
    onSave: (AccountModel) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var limitEnabled by remember { mutableStateOf(initial?.limitEnabled ?: false) }
    var limitText by remember { mutableStateOf(initial?.limitAmount?.takeIf { it > 0 }?.toString() ?: "") }
    var sendMethod by remember { mutableStateOf(initial?.sendMethod ?: defaultSendMethod) }
    var sendMode by remember { mutableStateOf(initial?.sendMode ?: defaultSendMode) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "حساب جديد" else "تعديل الحساب") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم العميل / الحساب") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("account_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تفعيل سقف المديونية", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = limitEnabled, onCheckedChange = { limitEnabled = it })
                }
                if (limitEnabled) {
                    OutlinedTextField(
                        value = limitText,
                        onValueChange = { limitText = it },
                        label = { Text("مبلغ السقف") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text("طريقة الإرسال", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SendMethod.entries.forEach { m ->
                        FilterChip(selected = sendMethod == m, onClick = { sendMethod = m }, label = { Text(m.labelAr) })
                    }
                }
                Text("وضع الإرسال", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SendMode.entries.forEach { m ->
                        FilterChip(selected = sendMode == m, onClick = { sendMode = m }, label = { Text(m.labelAr) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val acc = (initial ?: AccountModel(id = "", folderId = folderId, name = name, isPrivate = isPrivate)).copy(
                        name = name,
                        phone = phone,
                        limitEnabled = limitEnabled,
                        limitAmount = limitText.toDoubleOrNull() ?: 0.0,
                        sendMethod = sendMethod,
                        sendMode = sendMode,
                        isPrivate = isPrivate
                    )
                    onSave(acc)
                },
                modifier = Modifier.testTag("save_account_button")
            ) { Text("حفظ") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DualEntryDialog(
    accounts: List<AccountModel>,
    currencies: List<CurrencyItem>,
    defaultCurrency: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String, VoucherType, Double, String, String) -> Unit
) {
    var sourceId by remember { mutableStateOf(accounts.firstOrNull()?.id ?: "") }
    var targetId by remember { mutableStateOf(accounts.getOrNull(1)?.id ?: accounts.firstOrNull()?.id ?: "") }
    var sourceType by remember { mutableStateOf(VoucherType.DEBT) }
    var amountText by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf(defaultCurrency) }
    var note by remember { mutableStateOf("") }
    var expandSrc by remember { mutableStateOf(false) }
    var expandDst by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("قيد مزدوج بين حسابين") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExposedDropdownMenuBox(expanded = expandSrc, onExpandedChange = { expandSrc = it }) {
                    OutlinedTextField(
                        value = accounts.find { it.id == sourceId }?.name ?: "اختر الحساب الأول",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("الحساب الأول (المصدر)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandSrc) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expandSrc, onDismissRequest = { expandSrc = false }) {
                        accounts.forEach { acc ->
                            DropdownMenuItem(text = { Text(acc.name) }, onClick = { sourceId = acc.id; expandSrc = false })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VoucherType.entries.forEach { t ->
                        FilterChip(
                            selected = sourceType == t,
                            onClick = { sourceType = t },
                            label = { Text("في الأول: ${t.labelAr}") }
                        )
                    }
                }
                ExposedDropdownMenuBox(expanded = expandDst, onExpandedChange = { expandDst = it }) {
                    OutlinedTextField(
                        value = accounts.find { it.id == targetId }?.name ?: "اختر الحساب الثاني",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("الحساب الثاني (المقابل: ${if (sourceType == VoucherType.DEBT) "له" else "عليه"})") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandDst) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expandDst, onDismissRequest = { expandDst = false }) {
                        accounts.forEach { acc ->
                            DropdownMenuItem(text = { Text(acc.name) }, onClick = { targetId = acc.id; expandDst = false })
                        }
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("المبلغ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    currencies.forEach { c ->
                        FilterChip(selected = currency == c.code, onClick = { currency = c.code }, label = { Text(c.code) })
                    }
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
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    onConfirm(sourceId, targetId, sourceType, amt, currency, note)
                },
                enabled = accounts.size >= 2
            ) { Text("تنفيذ القيد") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
