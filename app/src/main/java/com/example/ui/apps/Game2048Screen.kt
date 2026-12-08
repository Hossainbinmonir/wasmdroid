package com.example.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.random.Random

private enum class MoveDirection { LEFT, RIGHT, UP, DOWN }

@Composable
fun Game2048Screen(
    bestScore: Int,
    onNewBestScore: (Int) -> Unit
) {
    var board by remember { mutableStateOf(createInitialBoard()) }
    var score by remember { mutableIntStateOf(0) }
    var gameOver by remember { mutableStateOf(false) }

    fun applyMove(dir: MoveDirection) {
        if (gameOver) return
        val (nextBoard, gained, moved) = slideBoard(board, dir)
        if (!moved) return
        val spawned = spawnTile(nextBoard)
        val updatedScore = score + gained
        board = spawned
        score = updatedScore
        if (updatedScore > bestScore) onNewBestScore(updatedScore)
        if (!canMove(spawned)) gameOver = true
    }

    fun resetGame() {
        board = createInitialBoard()
        score = 0
        gameOver = false
    }

    var dragX = 0f
    var dragY = 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFAF8EF))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "2048",
                style = MaterialTheme.typography.headlineMedium,
                color = Color(0xFF47699B)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                ScoreChip(label = "SCORE", value = score)
                ScoreChip(label = "BEST", value = maxOf(score, bestScore))
                IconButton(
                    onClick = ::resetGame,
                    modifier = Modifier.testTag("game2048_reset")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "New game", tint = Color(0xFF47699B))
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFBBADA0))
                .pointerInput(board, gameOver) {
                    detectDragGestures(
                        onDragStart = { dragX = 0f; dragY = 0f },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            dragX += dragAmount.x
                            dragY += dragAmount.y
                        },
                        onDragEnd = {
                            if (abs(dragX) > abs(dragY) && abs(dragX) > 30f) {
                                applyMove(if (dragX > 0) MoveDirection.RIGHT else MoveDirection.LEFT)
                            } else if (abs(dragY) > 30f) {
                                applyMove(if (dragY > 0) MoveDirection.DOWN else MoveDirection.UP)
                            }
                        }
                    )
                }
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (r in 0..3) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (c in 0..3) {
                            val value = board[r * 4 + c]
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(tileBackground(value)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (value > 0) {
                                    Text(
                                        text = value.toString(),
                                        fontSize = if (value >= 1024) 20.sp else 26.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (value <= 4) Color(0xFF776E65) else Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (gameOver) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xCCFAF8EF)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Game Over",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color(0xFF776E65)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = ::resetGame) {
                            Text("Try Again")
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Swipe board or tap arrows to merge tiles",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFF776E65)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { applyMove(MoveDirection.LEFT) }) { Text("←") }
            Button(onClick = { applyMove(MoveDirection.UP) }) { Text("↑") }
            Button(onClick = { applyMove(MoveDirection.DOWN) }) { Text("↓") }
            Button(onClick = { applyMove(MoveDirection.RIGHT) }) { Text("→") }
        }
    }
}

@Composable
private fun ScoreChip(label: String, value: Int) {
    Surface(
        color = Color(0xFFBBADA0),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFEEE4DA))
            Text(value.toString(), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

private fun tileBackground(value: Int): Color = when (value) {
    0 -> Color(0xFFCDC1B4)
    2 -> Color(0xFFEEE4DA)
    4 -> Color(0xFFEDE0C8)
    8 -> Color(0xFFF2B179)
    16 -> Color(0xFFF59563)
    32 -> Color(0xFFF67C5F)
    64 -> Color(0xFFF65E3B)
    128 -> Color(0xFFEDCF72)
    256 -> Color(0xFFEDCC61)
    512 -> Color(0xFFEDC850)
    1024 -> Color(0xFFEDC53F)
    else -> Color(0xFF47699B)
}

private fun createInitialBoard(): List<Int> = spawnTile(spawnTile(List(16) { 0 }))

private fun spawnTile(board: List<Int>): List<Int> {
    val empty = board.indices.filter { board[it] == 0 }
    if (empty.isEmpty()) return board
    val idx = empty[Random.nextInt(empty.size)]
    val next = board.toMutableList()
    next[idx] = if (Random.nextFloat() < 0.9f) 2 else 4
    return next
}

private fun slideLine(line: List<Int>): Triple<List<Int>, Int, Boolean> {
    val nonZero = line.filter { it != 0 }
    val merged = mutableListOf<Int>()
    var gained = 0
    var i = 0
    while (i < nonZero.size) {
        if (i + 1 < nonZero.size && nonZero[i] == nonZero[i + 1]) {
            val sum = nonZero[i] * 2
            merged.add(sum)
            gained += sum
            i += 2
        } else {
            merged.add(nonZero[i])
            i += 1
        }
    }
    while (merged.size < 4) merged.add(0)
    return Triple(merged, gained, merged != line)
}

private fun slideBoard(board: List<Int>, dir: MoveDirection): Triple<List<Int>, Int, Boolean> {
    val next = board.toMutableList()
    var totalGain = 0
    var anyMoved = false
    for (i in 0..3) {
        val indices = when (dir) {
            MoveDirection.LEFT -> listOf(i * 4, i * 4 + 1, i * 4 + 2, i * 4 + 3)
            MoveDirection.RIGHT -> listOf(i * 4 + 3, i * 4 + 2, i * 4 + 1, i * 4)
            MoveDirection.UP -> listOf(i, i + 4, i + 8, i + 12)
            MoveDirection.DOWN -> listOf(i + 12, i + 8, i + 4, i)
        }
        val line = indices.map { board[it] }
        val (slid, gain, moved) = slideLine(line)
        if (moved) anyMoved = true
        totalGain += gain
        indices.forEachIndexed { pos, boardIdx -> next[boardIdx] = slid[pos] }
    }
    return Triple(next, totalGain, anyMoved)
}

private fun canMove(board: List<Int>): Boolean {
    if (board.any { it == 0 }) return true
    for (r in 0..3) {
        for (c in 0..3) {
            val v = board[r * 4 + c]
            if (c < 3 && board[r * 4 + c + 1] == v) return true
            if (r < 3 && board[(r + 1) * 4 + c] == v) return true
        }
    }
    return false
}
