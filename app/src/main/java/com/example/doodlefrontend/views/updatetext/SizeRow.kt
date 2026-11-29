package com.example.doodlefrontend.views.updatetext

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.doodlefrontend.model.DoodleFont
import com.example.doodlefrontend.model.fontSizes
import kotlinx.coroutines.flow.MutableStateFlow


@Composable
fun SizeRow(
    font: MutableStateFlow<DoodleFont>,
    sizeSelected: MutableStateFlow<String>
) {

    val selectedFont by font.collectAsState()
    val selectedSize by sizeSelected.collectAsState()

    Row(modifier = Modifier.horizontalScroll(state = rememberScrollState())) {

        fontSizes.keys.forEach { size ->

            Box(
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .size(45.dp)
                    .border(
                        width = 2.dp,
                        color = Color.Black,
                        shape = CircleShape
                    )
                    .clip(CircleShape)
                    .background(
                        if (selectedSize == size) Color.Black else Color.White
                    )
                    .clickable(
                        onClick = {
                            sizeSelected.value = size
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {

                Text(
                    size,
                    color = if (selectedSize == size) Color.White else Color.Black,
                    fontFamily = selectedFont.fontFamily
                )

            }


        }


    }

}