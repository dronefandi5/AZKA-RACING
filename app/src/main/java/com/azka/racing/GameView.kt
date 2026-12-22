package com.azka.racing

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import kotlin.random.Random

class GameView(context: Context) : SurfaceView(context), Runnable {

    private var gameThread: Thread? = null
    private var isPlaying = false
    private var isGameOver = false
    private val surfaceHolder: SurfaceHolder = holder
    private val paint = Paint()

    // Ukuran layar
    private var screenWidth = 0
    private var screenHeight = 0

    // Posisi Motor Pemain
    private var playerX = 0f
    private var playerY = 0f
    private val motoWidth = 80f
    private val motoHeight = 160f

    // Garis Jalan & Kecepatan
    private var roadLineOffset = 0f
    private var gameSpeed = 18f
    private var score = 0
    private var highScore = 0

    // Daftar Motor Lawan
    private data class EnemyMoto(var x: Float, var y: Float, val color: Int)
    private val enemies = mutableListOf<EnemyMoto>()
    private var spawnTimer = 0

    // Kontrol Sentuh
    private var moveLeft = false
    private var moveRight = false

    init {
        paint.isAntiAlias = true
    }

    override fun run() {
        while (isPlaying) {
            if (!surfaceHolder.surface.isValid) continue
            update()
            draw()
            controlFPS()
        }
    }

    private fun update() {
        if (isGameOver) return

        // Inisialisasi posisi awal jika layar baru terbaca
        if (screenWidth == 0) {
            screenWidth = width
            screenHeight = height
            resetGame()
        }

        // Animasi garis jalan
        roadLineOffset += gameSpeed
        if (roadLineOffset > 150f) roadLineOffset = 0f

        // Gerakan Motor Pemain
        val moveSpeed = 16f
        val roadLeft = screenWidth * 0.15f
        val roadRight = screenWidth * 0.85f - motoWidth

        if (moveLeft && playerX > roadLeft) {
            playerX -= moveSpeed
        }
        if (moveRight && playerX < roadRight) {
            playerX += moveSpeed
        }

        // Memunculkan motor lawan
        spawnTimer++
        if (spawnTimer > 45) {
            spawnEnemy()
            spawnTimer = 0
        }

        // Update posisi musuh & deteksi tabrakan
        val playerRect = RectF(playerX + 10, playerY + 10, playerX + motoWidth - 10, playerY + motoHeight - 10)
        val iterator = enemies.iterator()
        while (iterator.hasNext()) {
            val enemy = iterator.next()
            enemy.y += gameSpeed * 0.85f

            val enemyRect = RectF(enemy.x + 10, enemy.y + 10, enemy.x + motoWidth - 10, enemy.y + motoHeight - 10)
            if (RectF.intersects(playerRect, enemyRect)) {
                isGameOver = true
                if (score > highScore) highScore = score
            }

            if (enemy.y > screenHeight) {
                iterator.remove()
                score += 10
                // Naikkan kecepatan secara bertahap
                if (score % 100 == 0) gameSpeed += 1.5f
            }
        }
    }

    private fun spawnEnemy() {
        val roadLeft = (screenWidth * 0.18f).toInt()
        val roadRight = (screenWidth * 0.82f - motoWidth).toInt()
        if (roadRight > roadLeft) {
            val randomX = Random.nextInt(roadLeft, roadRight).toFloat()
            val colors = listOf(Color.YELLOW, Color.CYAN, Color.MAGENTA, Color.GREEN)
            enemies.add(EnemyMoto(randomX, -motoHeight, colors.random()))
        }
    }

    private fun draw() {
        val canvas: Canvas = surfaceHolder.lockCanvas() ?: return

        // 1. Rumput (Latar Belakang)
        canvas.drawColor(Color.parseColor("#1B5E20"))

        // 2. Aspal Jalan Raya
        val roadLeft = screenWidth * 0.12f
        val roadRight = screenWidth * 0.88f
        paint.color = Color.parseColor("#263238")
        canvas.drawRect(roadLeft, 0f, roadRight, screenHeight.toFloat(), paint)

        // 3. Pembatas Jalan (Merah - Putih)
        paint.color = Color.WHITE
        canvas.drawRect(roadLeft - 15f, 0f, roadLeft, screenHeight.toFloat(), paint)
        canvas.drawRect(roadRight, 0f, roadRight + 15f, screenHeight.toFloat(), paint)

        // 4. Marka Jalan Putus-putus
        paint.color = Color.WHITE
        val centerX = screenWidth / 2f
        var y = roadLineOffset - 150f
        while (y < screenHeight) {
            canvas.drawRect(centerX - 8f, y, centerX + 8f, y + 80f, paint)
            y += 150f
        }

        // 5. Gambar Motor Pemain (Merah Racing)
        drawMotorcycle(canvas, playerX, playerY, Color.RED, isPlayer = true)

        // 6. Gambar Motor Lawan
        for (enemy in enemies) {
            drawMotorcycle(canvas, enemy.x, enemy.y, enemy.color, isPlayer = false)
        }

        // 7. UI Skor & Judul
        paint.color = Color.WHITE
        paint.textSize = 55f
        paint.isFakeBoldText = true
        canvas.drawText("AZKA RACING", 40f, 80f, paint)

        paint.textSize = 42f
        canvas.drawText("Skor: $score", 40f, 140f, paint)
        canvas.drawText("Terbaik: $highScore", screenWidth - 320f, 80f, paint)

        // 8. Layar Game Over
        if (isGameOver) {
            paint.color = Color.argb(180, 0, 0, 0)
            canvas.drawRect(0f, 0f, screenWidth.toFloat(), screenHeight.toFloat(), paint)

            paint.color = Color.RED
            paint.textSize = 90f
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText("TABRAKAN!", screenWidth / 2f, screenHeight / 2f - 60f, paint)

            paint.color = Color.WHITE
            paint.textSize = 48f
            canvas.drawText("Skor Akhir: $score", screenWidth / 2f, screenHeight / 2f + 20f, paint)
            canvas.drawText("Ketuk layar untuk main lagi", screenWidth / 2f, screenHeight / 2f + 100f, paint)
            paint.textAlign = Paint.Align.LEFT
        }

        surfaceHolder.unlockCanvasAndPost(canvas)
    }

    private fun drawMotorcycle(canvas: Canvas, x: Float, y: Float, bodyColor: Int, isPlayer: Boolean) {
        // Ban Depan & Belakang
        paint.color = Color.BLACK
        canvas.drawRoundRect(x + 25f, y, x + motoWidth - 25f, y + 35f, 10f, 10f, paint)
        canvas.drawRoundRect(x + 25f, y + motoHeight - 35f, x + motoWidth - 25f, y + motoHeight, 10f, 10f, paint)

        // Bodi Motor
        paint.color = bodyColor
        canvas.drawRoundRect(x + 15f, y + 25f, x + motoWidth - 15f, y + motoHeight - 25f, 20f, 20f, paint)

        // Stang Motor
        paint.color = Color.LTGRAY
        canvas.drawRect(x + 5f, y + 40f, x + motoWidth - 5f, y + 52f, paint)

        // Helm Pembalap
        paint.color = if (isPlayer) Color.WHITE else Color.DKGRAY
        canvas.drawCircle(x + motoWidth / 2f, y + motoHeight / 2f, 22f, paint)
    }

    private fun resetGame() {
        playerX = (screenWidth / 2f) - (motoWidth / 2f)
        playerY = screenHeight - motoHeight - 120f
        enemies.clear()
        score = 0
        gameSpeed = 18f
        isGameOver = false
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                if (isGameOver && event.action == MotionEvent.ACTION_DOWN) {
                    resetGame()
                    return true
                }
                if (event.x < screenWidth / 2f) {
                    moveLeft = true
                    moveRight = false
                } else {
                    moveRight = true
                    moveLeft = false
                }
            }
            MotionEvent.ACTION_UP -> {
                moveLeft = false
                moveRight = false
            }
        }
        return true
    }

    private fun controlFPS() {
        try {
            Thread.sleep(16) // ~60 FPS
        } catch (e: InterruptedException) {
            e.printStackTrace()
        }
    }

    fun resume() {
        isPlaying = true
        gameThread = Thread(this)
        gameThread?.start()
    }

    fun pause() {
        isPlaying = false
        try {
            gameThread?.join()
        } catch (e: InterruptedException) {
            e.printStackTrace()
        }
    }
}
