package com.example.doodlefrontend.views.updatetext

import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import com.example.doodlefrontend.model.DoodleFont
import com.example.doodlefrontend.ui.theme.notcursiveFont
import com.example.doodlefrontend.viewmodels.UpdateTextViewModel

@Composable
fun Header(
    updateTextViewModel: UpdateTextViewModel,
    textFieldState: TextFieldState,
    color: Color,
    font: DoodleFont,
    size: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            "Update Text",
            fontFamily = notcursiveFont,
            fontSize = 24.sp,
            color = Color.Black
        )
        Button(
            onClick = {
                Log.d("onclick", "Header: ${font.name}")
                updateTextViewModel.update(
                    payload = textFieldState.text.toString(),
                    color = color.toArgb().toString(),
                    font = font.name,
                    size = size
                )
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color.Black)
        ) {
            Text("Done", style = TextStyle(color = Color.White))
        }
    }
}
