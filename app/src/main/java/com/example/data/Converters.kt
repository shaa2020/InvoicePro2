package com.example.data

import androidx.room.TypeConverter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

class Converters {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val itemType = Types.newParameterizedType(List::class.java, InvoiceItem::class.java)
    private val itemAdapter = moshi.adapter<List<InvoiceItem>>(itemType)

    private val taxType = Types.newParameterizedType(List::class.java, CustomTaxRate::class.java)
    private val taxAdapter = moshi.adapter<List<CustomTaxRate>>(taxType)

    @TypeConverter
    fun fromItemList(value: List<InvoiceItem>?): String {
        return itemAdapter.toJson(value ?: emptyList())
    }

    @TypeConverter
    fun toItemList(value: String?): List<InvoiceItem> {
        if (value.isNullOrEmpty()) return emptyList()
        return try {
            itemAdapter.fromJson(value) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    @TypeConverter
    fun fromTaxRateList(value: List<CustomTaxRate>?): String {
        return taxAdapter.toJson(value ?: emptyList())
    }

    @TypeConverter
    fun toTaxRateList(value: String?): List<CustomTaxRate> {
        if (value.isNullOrEmpty()) return emptyList()
        return try {
            taxAdapter.fromJson(value) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
}

