package com.example.induztekprotocolos.data

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri

interface LectorImagen {

    fun deBitmap(foto: Bitmap): ByteArray

    fun deUri(uri: Uri): ByteArray?
}

class LectorImagenAndroid(private val context: Context) : LectorImagen {

    override fun deBitmap(foto: Bitmap): ByteArray = ConvertidorImagen.aBytes(foto)

    override fun deUri(uri: Uri): ByteArray? =
        ConvertidorImagen.desdeUri(context, uri)?.let { ConvertidorImagen.aBytes(it) }
}
