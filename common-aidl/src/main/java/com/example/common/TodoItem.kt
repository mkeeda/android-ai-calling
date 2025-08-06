package com.example.common

import android.os.Parcel
import android.os.Parcelable
import java.util.UUID

data class TodoItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) : Parcelable {
    
    constructor(parcel: Parcel) : this(
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readByte() != 0.toByte(),
        parcel.readLong(),
        parcel.readLong()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(id)
        parcel.writeString(title)
        parcel.writeString(description)
        parcel.writeByte(if (isCompleted) 1 else 0)
        parcel.writeLong(createdAt)
        parcel.writeLong(updatedAt)
    }

    override fun describeContents(): Int = 0

    companion object CREATOR : Parcelable.Creator<TodoItem> {
        override fun createFromParcel(parcel: Parcel): TodoItem = TodoItem(parcel)
        override fun newArray(size: Int): Array<TodoItem?> = arrayOfNulls(size)
    }
    
    fun copy(
        title: String = this.title,
        description: String = this.description,
        isCompleted: Boolean = this.isCompleted
    ): TodoItem = TodoItem(
        id = this.id,
        title = title,
        description = description,
        isCompleted = isCompleted,
        createdAt = this.createdAt,
        updatedAt = System.currentTimeMillis()
    )
}