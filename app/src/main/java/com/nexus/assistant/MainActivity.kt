package com.nexus.assistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NexusScreen()
        }
    }
}

@Composable
fun NexusScreen() {
    var listening by remember { mutableStateOf(false) }

    val cyan = Color(0xFF00D9FF)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF071522),
                        Color(0xFF020609)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Text(
                text = "NEXUS",
                color = cyan,
                fontSize = 36.sp
            )

            Text(
                text = "PERSONAL AI ASSISTANT",
                color = Color.LightGray,
                fontSize = 12.sp
            )

            Box(
                modifier = Modifier
                    .size(190.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Color(0xFF087AAB),
                                Color(0xFF063044),
                                Color(0xFF071522)
                            )
                        ),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "N",
                    color = cyan,
                    fontSize = 75.sp
                )
            }

            Text(
                text = if (listening) "LISTENING" else "ONLINE",
                color = cyan,
                fontSize = 16.sp
            )

            Button(
                onClick = { listening = !listening },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF087AAB)
                )
            ) {
                Text(
                    if (listening) "STOP" else "ACTIVATE"
                )
            }

            Text(
                text = "NEXUS v1.0",
                color = Color.Gray,
                fontSize = 11.sp
            )
        }
    }
}
