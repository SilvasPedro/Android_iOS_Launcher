package com.silvaspedro.ioslauncher.data

import android.content.ComponentName
import android.os.UserHandle
import androidx.compose.ui.graphics.ImageBitmap

/** Um app instalado que pode aparecer na Tela de Início. */
data class AppInfo(
    /** Chave estável: "pacote/atividade#serialDoUsuário". */
    val key: String,
    val label: String,
    val component: ComponentName,
    val user: UserHandle,
    val icon: ImageBitmap,
)
