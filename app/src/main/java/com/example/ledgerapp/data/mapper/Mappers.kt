package com.example.ledgerapp.data.mapper

import com.example.ledgerapp.auth.model.Customer
import com.example.ledgerapp.auth.model.Shop
import com.example.ledgerapp.auth.model.Transaction
import com.example.ledgerapp.data.local.entity.CustomerEntity
import com.example.ledgerapp.data.local.entity.ShopEntity
import com.example.ledgerapp.data.local.entity.TransactionEntity

fun ShopEntity.toDomain(): Shop = Shop(
    id = id,
    name = name,
    ownerUserId = ownerUserId,
    status = status,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Shop.toEntity(): ShopEntity = ShopEntity(
    id = id,
    name = name,
    ownerUserId = ownerUserId,
    status = status,
    createdAt = createdAt ?: "",
    updatedAt = updatedAt ?: ""
)

fun CustomerEntity.toDomain(): Customer = Customer(
    id = id,
    shopId = shopId,
    firstName = firstName,
    lastName = lastName,
    reference = reference,
    status = status,
    mergedIntoCustomerId = mergedIntoCustomerId,
    settledAt = settledAt,
    archivedAt = archivedAt,
    createdBy = createdBy,
    updatedBy = updatedBy,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Customer.toEntity(): CustomerEntity = CustomerEntity(
    id = id,
    shopId = shopId,
    firstName = firstName,
    lastName = lastName,
    reference = reference,
    status = status,
    mergedIntoCustomerId = mergedIntoCustomerId,
    settledAt = settledAt,
    archivedAt = archivedAt,
    createdBy = createdBy,
    updatedBy = updatedBy,
    createdAt = createdAt ?: "",
    updatedAt = updatedAt ?: ""
)

fun TransactionEntity.toDomain(): Transaction = Transaction(
    id = id,
    shopId = shopId,
    customerId = customerId,
    type = type,
    amount = amount.toString(),
    note = note,
    parentTransactionId = parentTransactionId,
    createdBy = createdBy,
    updatedBy = updatedBy,
    version = version,
    isVoided = isVoided,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Transaction.toEntity(): TransactionEntity = TransactionEntity(
    id = id,
    shopId = shopId,
    customerId = customerId,
    type = type,
    amount = amount.toDoubleOrNull() ?: 0.0,
    note = note,
    parentTransactionId = parentTransactionId,
    createdBy = createdBy,
    updatedBy = updatedBy,
    version = version,
    isVoided = isVoided,
    createdAt = createdAt ?: "",
    updatedAt = updatedAt ?: ""
)
