package com.silvaspedro.ioslauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.silvaspedro.ioslauncher.data.AppInfo

private val SystemBlue = Color(0xFF0A84FF)
private val SystemRed = Color(0xFFFF453A)

/** Alerta no estilo iOS para o botão "–" do modo de edição. */
@Composable
fun RemoveAppDialog(
    app: AppInfo,
    onDismiss: () -> Unit,
    onHide: () -> Unit,
    onUninstall: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(280.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xF0262629)),
        ) {
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Remover “${app.label}”?",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Remover da Tela de Início mantém o app instalado.",
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(18.dp))
            DialogButton("Apagar App", SystemRed, onUninstall)
            DialogButton("Remover da Tela de Início", SystemBlue, onHide)
            DialogButton("Cancelar", SystemBlue, onDismiss, bold = true)
        }
    }
}

@Composable
private fun DialogButton(text: String, color: Color, onClick: () -> Unit, bold: Boolean = false) {
    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
    Text(
        text = text,
        color = color,
        fontSize = 17.sp,
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
    )
}
