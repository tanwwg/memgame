package com.example.memgame

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.memgame.ui.theme.MemgameTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MemgameTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        GameView()
                    }
                }
            }
        }
    }
}

data class GameButtonState(
    val text: String,
    val isEnabled: Boolean,
    val isPulse: Boolean
)

data class GameUiState(
    val buttons: List<GameButtonState>,
    val text: String = ""
)

var disabledButtons = listOf(
    GameButtonState("1", false, false),
    GameButtonState("2", false, false),
    GameButtonState("3", false, false),
    GameButtonState("4", false, false),
);
var enabledButtons = disabledButtons.map {
    it.copy(isEnabled = true)
}

fun random4(): List<Int> {
    return List(4) { Random.nextInt(0, 4) }
}

class GameController {

    val scope = CoroutineScope(Dispatchers.Default)
    var uiState = MutableStateFlow<GameUiState>(GameUiState(disabledButtons))

    var order = random4()
    var pressed = mutableListOf<Int>()

    suspend fun pulseButton(i: Int) {
        var buttons = disabledButtons.toMutableList()
        buttons[i] = buttons[i].copy(isPulse = true)
        uiState.emit(GameUiState(buttons))
    }

    suspend fun showOrder() {
        for (i in order) {
            pulseButton(i)
            delay(1000)
            uiState.emit(GameUiState(disabledButtons))
            delay(200)
        }
        uiState.emit(GameUiState(enabledButtons))
    }

    fun onButtonClick(i: Int) {
        pressed.add(i)
        val text = pressed.map { it + 1 }.joinToString(", ")
        uiState.value = GameUiState(enabledButtons, text)

        if (pressed.size == order.size) {
            uiState.value = GameUiState(disabledButtons)
            println("${pressed} == ${order}")

            if (pressed == order) {
                pressed.clear()
                order = random4()
                scope.launch {
                    uiState.emit(GameUiState(disabledButtons, "YOU WON!"))
                    delay(1000)
                    showOrder()
                }
            } else {
                pressed.clear()
                scope.launch { showOrder() }
            }
        }

    }
}


@Composable fun GameButton(state: GameButtonState, onClick: () -> Unit = {}) {
    var alpha = remember { Animatable(0f) }

    LaunchedEffect(state.isPulse) {
        if (state.isPulse) {
            while(true) {
                alpha.animateTo(1f, tween(1000))
                alpha.animateTo(0f, tween(400))
            }
        } else {
            alpha.snapTo(0f)
        }
    }

    Button(
        onClick = onClick,
        enabled = state.isEnabled,
        modifier = Modifier.width(128.dp).height(64.dp),
        border = BorderStroke(8.dp, Color.Red.copy(alpha = alpha.value))
    ) {
        Text(state.text)
    }
}

@Composable fun GameView() {
    val gameState = remember { GameController() }
    val uiState = gameState.uiState.collectAsState()

    LaunchedEffect(Unit) {
        gameState.showOrder()
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp))
    {
        Text("Memory Game", style = MaterialTheme.typography.titleLarge)
        ButtonsView(uiState.value.buttons, { i -> gameState.onButtonClick(i) })
        Text(uiState.value.text)
    }
}

@Composable
fun ButtonsView(buttons: List<GameButtonState>, onClick: (Int) -> Unit = {}) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GameButton(buttons[0], { onClick(0) })
            GameButton(buttons[1], { onClick(1) })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GameButton(buttons[2], { onClick(2) })
            GameButton(buttons[3], { onClick(3) })
        }
    }
}

@Preview @Composable fun ButtonsPreview() {
    ButtonsView(listOf(
        GameButtonState("1", true, false),
        GameButtonState("2", false, true),
        GameButtonState("3", true, false),
        GameButtonState("4", true, false),
    ))
}

@Preview @Composable fun ButtonPreview() {
    Column {
        GameButton(GameButtonState("1", true, false))
        GameButton(GameButtonState("1", false, false))
        GameButton(GameButtonState("1", false, true))
    }
}
