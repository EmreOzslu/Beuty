package com.beuty.app.data.db

import androidx.room.TypeConverter
import java.nio.ByteBuffer
import java.nio.ByteOrder

class Converters {
    @TypeConverter
    fun floatArrayToBytes(value: FloatArray?): ByteArray? = value?.let {
        val buffer = ByteBuffer.allocate(it.size * Float.SIZE_BYTES).order(ByteOrder.LITTLE_ENDIAN)
        buffer.asFloatBuffer().put(it)
        buffer.array()
    }

    @TypeConverter
    fun bytesToFloatArray(value: ByteArray?): FloatArray? = value?.let {
        val floats = ByteBuffer.wrap(it).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
        FloatArray(floats.remaining()).also { out -> floats.get(out) }
    }
}
