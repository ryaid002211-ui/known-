package com.example.data.local

import com.example.domain.*
import org.json.JSONArray
import org.json.JSONObject

object JsonMappers {

    // --- Sales & Invoice Row Serializers ---
    fun encodeSalesRows(rows: List<SalesRow>): String {
        val arr = JSONArray()
        rows.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id)
                put("s1n", r.s1n); put("s1m", r.s1m)
                put("s2n", r.s2n); put("s2m", r.s2m)
                put("s3n", r.s3n); put("s3m", r.s3m)
            })
        }
        return arr.toString()
    }

    fun decodeSalesRows(json: String): List<SalesRow> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            SalesRow(
                id = o.optString("id"),
                s1n = o.optDouble("s1n", 0.0), s1m = o.optDouble("s1m", 0.0),
                s2n = o.optDouble("s2n", 0.0), s2m = o.optDouble("s2m", 0.0),
                s3n = o.optDouble("s3n", 0.0), s3m = o.optDouble("s3m", 0.0)
            )
        }
    }.getOrDefault(emptyList())

    fun encodeNamedRows(rows: List<NamedQtyAmountRow>): String {
        val arr = JSONArray()
        rows.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id); put("label", r.label)
                put("qty", r.qty); put("amount", r.amount)
            })
        }
        return arr.toString()
    }

    fun decodeNamedRows(json: String): List<NamedQtyAmountRow> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            NamedQtyAmountRow(
                id = o.optString("id"),
                label = o.optString("label"),
                qty = o.optDouble("qty", 0.0),
                amount = o.optDouble("amount", 0.0)
            )
        }
    }.getOrDefault(emptyList())

    fun encodeCashFlowRows(rows: List<CashFlowRow>): String {
        val arr = JSONArray()
        rows.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id); put("label", r.label); put("amount", r.amount)
            })
        }
        return arr.toString()
    }

    fun decodeCashFlowRows(json: String): List<CashFlowRow> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            CashFlowRow(
                id = o.optString("id"),
                label = o.optString("label"),
                amount = o.optDouble("amount", 0.0)
            )
        }
    }.getOrDefault(emptyList())

    fun encodeInvoiceCurrencyRows(rows: List<InvoiceCurrencyRow>): String {
        val arr = JSONArray()
        rows.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id); put("currencyCode", r.currencyCode)
                put("currencyName", r.currencyName); put("amount", r.amount)
                put("exchangeRate", r.exchangeRate)
            })
        }
        return arr.toString()
    }

    fun decodeInvoiceCurrencyRows(json: String): List<InvoiceCurrencyRow> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            InvoiceCurrencyRow(
                id = o.optString("id"),
                currencyCode = o.optString("currencyCode", "SAR"),
                currencyName = o.optString("currencyName", "ريال سعودي"),
                amount = o.optDouble("amount", 0.0),
                exchangeRate = o.optDouble("exchangeRate", 1.0)
            )
        }
    }.getOrDefault(emptyList())

    fun encodeWeeklyRows(rows: List<WeeklyDayRow>): String {
        val arr = JSONArray()
        rows.forEach { r ->
            arr.put(JSONObject().apply {
                put("dateLabel", r.dateLabel); put("dayName", r.dayName)
                put("invoiceId", r.invoiceId ?: ""); put("sellerName", r.sellerName)
                put("qty", r.qty); put("cashQty", r.cashQty); put("debtQty", r.debtQty); put("expenseQty", r.expenseQty)
                put("saleGross", r.saleGross); put("outAmt", r.outAmt); put("cashNet", r.cashNet)
                put("weeklyAmt", r.weeklyAmt); put("weeklySalesAmt", r.weeklySalesAmt); put("prevAmt", r.prevAmt)
                put("sarOriginal", r.sarOriginal); put("sarConverted", r.sarConverted)
                put("omrOriginal", r.omrOriginal); put("omrConverted", r.omrConverted)
                put("aedOriginal", r.aedOriginal); put("aedConverted", r.aedConverted)
                put("yerConverted", r.yerConverted)
            })
        }
        return arr.toString()
    }

    fun decodeWeeklyRows(json: String): List<WeeklyDayRow> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            WeeklyDayRow(
                dateLabel = o.optString("dateLabel"),
                dayName = o.optString("dayName"),
                invoiceId = o.optString("invoiceId").takeIf { it.isNotBlank() },
                sellerName = o.optString("sellerName"),
                qty = o.optDouble("qty", 0.0),
                cashQty = o.optDouble("cashQty", 0.0),
                debtQty = o.optDouble("debtQty", 0.0),
                expenseQty = o.optDouble("expenseQty", 0.0),
                saleGross = o.optDouble("saleGross", 0.0),
                outAmt = o.optDouble("outAmt", 0.0),
                cashNet = o.optDouble("cashNet", 0.0),
                weeklyAmt = o.optDouble("weeklyAmt", 0.0),
                weeklySalesAmt = o.optDouble("weeklySalesAmt", 0.0),
                prevAmt = o.optDouble("prevAmt", 0.0),
                sarOriginal = o.optDouble("sarOriginal", 0.0),
                sarConverted = o.optDouble("sarConverted", 0.0),
                omrOriginal = o.optDouble("omrOriginal", 0.0),
                omrConverted = o.optDouble("omrConverted", 0.0),
                aedOriginal = o.optDouble("aedOriginal", 0.0),
                aedConverted = o.optDouble("aedConverted", 0.0),
                yerConverted = o.optDouble("yerConverted", 0.0)
            )
        }
    }.getOrDefault(emptyList())

    // --- Entity <-> Domain ---
    fun CurrencyEntity.toDomain() = CurrencyItem(code, name, symbol, subUnit, sellRate, buyRate, isDefault)
    fun CurrencyItem.toEntity() = CurrencyEntity(code, name, symbol, subUnit, sellRate, buyRate, isDefault)

    fun FolderEntity.toDomain() = FolderModel(
        id = id, name = name, note = note, imageUri = imageUri, sortOrder = sortOrder,
        kind = runCatching { FolderKind.valueOf(kind) }.getOrDefault(FolderKind.GENERAL),
        createdAt = createdAt
    )
    fun FolderModel.toEntity() = FolderEntity(id, name, note, imageUri, sortOrder, kind.name, createdAt)

    fun AccountEntity.toDomain() = AccountModel(
        id = id, folderId = folderId, name = name, phone = phone,
        limitEnabled = limitEnabled, limitAmount = limitAmount,
        sendMethod = runCatching { SendMethod.valueOf(sendMethod) }.getOrDefault(SendMethod.WHATSAPP),
        sendMode = runCatching { SendMode.valueOf(sendMode) }.getOrDefault(SendMode.CONFIRM),
        isPrivate = isPrivate, createdAt = createdAt
    )
    fun AccountModel.toEntity() = AccountEntity(
        id, folderId, name, phone, limitEnabled, limitAmount,
        sendMethod.name, sendMode.name, isPrivate, createdAt
    )

    fun VoucherEntity.toDomain() = VoucherModel(
        id = id, accountId = accountId,
        type = runCatching { VoucherType.valueOf(type) }.getOrDefault(VoucherType.DEBT),
        amount = amount, currencyCode = currencyCode, note = note, imageUri = imageUri,
        timestamp = timestamp, linkedGroupId = linkedGroupId, isAutoFx = isAutoFx
    )
    fun VoucherModel.toEntity() = VoucherEntity(
        id, accountId, type.name, amount, currencyCode, note, imageUri, timestamp, linkedGroupId, isAutoFx
    )

    fun DailyInvoiceEntity.toDomain() = DailyInvoiceModel(
        id = id, folderId = folderId, weeklyFilterId = weeklyFilterId,
        dateMillis = dateMillis, dateLabel = dateLabel, sellerName = sellerName,
        tableNumber = tableNumber, weekLocation = weekLocation, enteredQty = enteredQty,
        salesColumnsCount = salesColumnsCount, photoUri = photoUri,
        salesRows = decodeSalesRows(salesRowsJson),
        debtRows = decodeNamedRows(debtRowsJson),
        outQtyRows = decodeNamedRows(outQtyRowsJson),
        receivedRows = decodeCashFlowRows(receivedRowsJson),
        outCashRows = decodeCashFlowRows(outCashRowsJson),
        withdrawRows = decodeCashFlowRows(withdrawRowsJson),
        weeklyRows = decodeCashFlowRows(weeklyRowsJson),
        currencyRows = decodeInvoiceCurrencyRows(currencyRowsJson),
        createdAt = createdAt, updatedAt = updatedAt
    )
    fun DailyInvoiceModel.toEntity() = DailyInvoiceEntity(
        id, folderId, weeklyFilterId, dateMillis, dateLabel, sellerName, tableNumber,
        weekLocation, enteredQty, salesColumnsCount, photoUri,
        encodeSalesRows(salesRows), encodeNamedRows(debtRows), encodeNamedRows(outQtyRows),
        encodeCashFlowRows(receivedRows), encodeCashFlowRows(outCashRows),
        encodeCashFlowRows(withdrawRows), encodeCashFlowRows(weeklyRows),
        encodeInvoiceCurrencyRows(currencyRows), createdAt, updatedAt
    )

    fun WeeklyFilterEntity.toDomain() = WeeklyFilterModel(
        id = id, folderId = folderId, name = name,
        startDateMillis = startDateMillis, endDateMillis = endDateMillis,
        rows = decodeWeeklyRows(rowsJson), createdAt = createdAt
    )
    fun WeeklyFilterModel.toEntity() = WeeklyFilterEntity(
        id, folderId, name, startDateMillis, endDateMillis, encodeWeeklyRows(rows), createdAt
    )

    fun PurchaseWeekEntity.toDomain() = PurchaseWeekModel(
        id, weekLabel, dateLabel, purchaseAmount, expenseAmount, weeklySalesAmount, sellerSharePercent, notes, createdAt
    )
    fun PurchaseWeekModel.toEntity() = PurchaseWeekEntity(
        id, weekLabel, dateLabel, purchaseAmount, expenseAmount, weeklySalesAmount, sellerSharePercent, notes, createdAt
    )

    fun CashboxEntity.toDomain() = CashboxModel(id, name, currencyCode, notes, createdAt)
    fun CashboxModel.toEntity() = CashboxEntity(id, name, currencyCode, notes, createdAt)

    fun CashboxTxEntity.toDomain() = CashboxTxModel(
        id = id, cashboxId = cashboxId, targetCashboxId = targetCashboxId,
        txType = runCatching { CashboxTxType.valueOf(txType) }.getOrDefault(CashboxTxType.RECEIPT),
        amount = amount, currencyCode = currencyCode, buyRate = buyRate, sellRate = sellRate,
        commission = commission, note = note, isAutoFx = isAutoFx, sourceTxId = sourceTxId, timestamp = timestamp
    )
    fun CashboxTxModel.toEntity() = CashboxTxEntity(
        id, cashboxId, targetCashboxId, txType.name, amount, currencyCode, buyRate, sellRate,
        commission, note, isAutoFx, sourceTxId, timestamp
    )

    fun TrashItemEntity.toDomain() = TrashItemModel(
        id = id,
        entityType = runCatching { TrashEntityType.valueOf(entityType) }.getOrDefault(TrashEntityType.VOUCHER),
        title = title, parentId = parentId, payloadJson = payloadJson, deletedAt = deletedAt
    )
    fun TrashItemModel.toEntity() = TrashItemEntity(id, entityType.name, title, parentId, payloadJson, deletedAt)

    fun AppSettingsEntity.toDomain() = AppSettingsModel(
        companyName = companyName, headerSubtitle = headerSubtitle, specialty = specialty,
        themeMode = themeMode, fontScale = fontScale, paperSize = paperSize, printColor = printColor,
        showBalanceInPrint = showBalanceInPrint, signatureText = signatureText,
        defaultSendMethod = runCatching { SendMethod.valueOf(defaultSendMethod) }.getOrDefault(SendMethod.WHATSAPP),
        defaultSendMode = runCatching { SendMode.valueOf(defaultSendMode) }.getOrDefault(SendMode.CONFIRM),
        appPinEnabled = appPinEnabled, appPinCode = appPinCode,
        autoBackupEnabled = autoBackupEnabled, lastAutoBackupAt = lastAutoBackupAt
    )
    fun AppSettingsModel.toEntity() = AppSettingsEntity(
        id = 1, companyName = companyName, headerSubtitle = headerSubtitle, specialty = specialty,
        themeMode = themeMode, fontScale = fontScale, paperSize = paperSize, printColor = printColor,
        showBalanceInPrint = showBalanceInPrint, signatureText = signatureText,
        defaultSendMethod = defaultSendMethod.name, defaultSendMode = defaultSendMode.name,
        appPinEnabled = appPinEnabled, appPinCode = appPinCode,
        autoBackupEnabled = autoBackupEnabled, lastAutoBackupAt = lastAutoBackupAt
    )

    // --- Individual Payload Serialization for Trash ---
    fun folderToJson(f: FolderModel) = JSONObject().apply {
        put("id", f.id); put("name", f.name); put("note", f.note); put("imageUri", f.imageUri ?: "")
        put("sortOrder", f.sortOrder); put("kind", f.kind.name); put("createdAt", f.createdAt)
    }
    fun jsonToFolder(o: JSONObject) = FolderModel(
        id = o.getString("id"), name = o.getString("name"), note = o.optString("note"),
        imageUri = o.optString("imageUri").takeIf { it.isNotBlank() },
        sortOrder = o.optInt("sortOrder", 0),
        kind = runCatching { FolderKind.valueOf(o.optString("kind")) }.getOrDefault(FolderKind.GENERAL),
        createdAt = o.optLong("createdAt", System.currentTimeMillis())
    )

    fun accountToJson(a: AccountModel) = JSONObject().apply {
        put("id", a.id); put("folderId", a.folderId); put("name", a.name); put("phone", a.phone)
        put("limitEnabled", a.limitEnabled); put("limitAmount", a.limitAmount)
        put("sendMethod", a.sendMethod.name); put("sendMode", a.sendMode.name)
        put("isPrivate", a.isPrivate); put("createdAt", a.createdAt)
    }
    fun jsonToAccount(o: JSONObject) = AccountModel(
        id = o.getString("id"), folderId = o.getString("folderId"), name = o.getString("name"),
        phone = o.optString("phone"), limitEnabled = o.optBoolean("limitEnabled", false),
        limitAmount = o.optDouble("limitAmount", 0.0),
        sendMethod = runCatching { SendMethod.valueOf(o.optString("sendMethod")) }.getOrDefault(SendMethod.WHATSAPP),
        sendMode = runCatching { SendMode.valueOf(o.optString("sendMode")) }.getOrDefault(SendMode.CONFIRM),
        isPrivate = o.optBoolean("isPrivate", false),
        createdAt = o.optLong("createdAt", System.currentTimeMillis())
    )

    fun voucherToJson(v: VoucherModel) = JSONObject().apply {
        put("id", v.id); put("accountId", v.accountId); put("type", v.type.name)
        put("amount", v.amount); put("currencyCode", v.currencyCode); put("note", v.note)
        put("imageUri", v.imageUri ?: ""); put("timestamp", v.timestamp)
        put("linkedGroupId", v.linkedGroupId ?: ""); put("isAutoFx", v.isAutoFx)
    }
    fun jsonToVoucher(o: JSONObject) = VoucherModel(
        id = o.getString("id"), accountId = o.getString("accountId"),
        type = runCatching { VoucherType.valueOf(o.optString("type")) }.getOrDefault(VoucherType.DEBT),
        amount = o.optDouble("amount", 0.0), currencyCode = o.optString("currencyCode", "YER"),
        note = o.optString("note"), imageUri = o.optString("imageUri").takeIf { it.isNotBlank() },
        timestamp = o.optLong("timestamp", System.currentTimeMillis()),
        linkedGroupId = o.optString("linkedGroupId").takeIf { it.isNotBlank() },
        isAutoFx = o.optBoolean("isAutoFx", false)
    )

    fun invoiceToJson(inv: DailyInvoiceModel) = JSONObject().apply {
        put("id", inv.id); put("folderId", inv.folderId); put("weeklyFilterId", inv.weeklyFilterId ?: "")
        put("dateMillis", inv.dateMillis); put("dateLabel", inv.dateLabel); put("sellerName", inv.sellerName)
        put("tableNumber", inv.tableNumber); put("weekLocation", inv.weekLocation); put("enteredQty", inv.enteredQty)
        put("salesColumnsCount", inv.salesColumnsCount); put("photoUri", inv.photoUri ?: "")
        put("salesRowsJson", encodeSalesRows(inv.salesRows))
        put("debtRowsJson", encodeNamedRows(inv.debtRows))
        put("outQtyRowsJson", encodeNamedRows(inv.outQtyRows))
        put("receivedRowsJson", encodeCashFlowRows(inv.receivedRows))
        put("outCashRowsJson", encodeCashFlowRows(inv.outCashRows))
        put("withdrawRowsJson", encodeCashFlowRows(inv.withdrawRows))
        put("weeklyRowsJson", encodeCashFlowRows(inv.weeklyRows))
        put("currencyRowsJson", encodeInvoiceCurrencyRows(inv.currencyRows))
        put("createdAt", inv.createdAt); put("updatedAt", inv.updatedAt)
    }
    fun jsonToInvoice(o: JSONObject) = DailyInvoiceModel(
        id = o.getString("id"), folderId = o.getString("folderId"),
        weeklyFilterId = o.optString("weeklyFilterId").takeIf { it.isNotBlank() },
        dateMillis = o.optLong("dateMillis", System.currentTimeMillis()),
        dateLabel = o.optString("dateLabel"), sellerName = o.optString("sellerName"),
        tableNumber = o.optString("tableNumber"), weekLocation = o.optString("weekLocation"),
        enteredQty = o.optDouble("enteredQty", 0.0), salesColumnsCount = o.optInt("salesColumnsCount", 2),
        photoUri = o.optString("photoUri").takeIf { it.isNotBlank() },
        salesRows = decodeSalesRows(o.optString("salesRowsJson")),
        debtRows = decodeNamedRows(o.optString("debtRowsJson")),
        outQtyRows = decodeNamedRows(o.optString("outQtyRowsJson")),
        receivedRows = decodeCashFlowRows(o.optString("receivedRowsJson")),
        outCashRows = decodeCashFlowRows(o.optString("outCashRowsJson")),
        withdrawRows = decodeCashFlowRows(o.optString("withdrawRowsJson")),
        weeklyRows = decodeCashFlowRows(o.optString("weeklyRowsJson")),
        currencyRows = decodeInvoiceCurrencyRows(o.optString("currencyRowsJson")),
        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
    )
}
