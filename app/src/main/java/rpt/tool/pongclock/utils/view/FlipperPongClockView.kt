@file:Suppress("DEPRECATION")

package rpt.tool.pongclock.utils.view

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.core.content.ContextCompat
import androidx.core.graphics.withSave
import rpt.tool.pongclock.R
import rpt.tool.pongclock.utils.data.Bumper
import rpt.tool.pongclock.utils.data.BallState
import java.util.Date
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

class FlipperPongClockView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : SurfaceView(context, attrs, defStyleAttr), SurfaceHolder.Callback {

    private var thread: FlipperPongThread? = null

    private fun colorCompat(resId: Int): Int = ContextCompat.getColor(context, resId)

    inner class FlipperPongThread(private val surfaceHolder: SurfaceHolder) : Thread() {
        @Volatile private var running = false
        @Volatile private var pendingWidth = -1
        @Volatile private var pendingHeight = -1

        private var canvasWidth = 0
        private var canvasHeight = 0
        private var canvasWidth2 = 0
        private var canvasHeight2 = 0

        private var numberScale = 5f
        private var number1X = 0
        private var number2X = 0
        private var number3X = 0
        private var number4X = 0

        private var currentHours = 0
        private var currentMinutes = 0
        private var score = 0
        private val date = Date()

        private val colorBg = colorCompat(R.color.black)
        private val colorNeonCyan = colorCompat(R.color.cyan)
        private val colorNeonRed = colorCompat(R.color.red)
        private val colorWhite = colorCompat(R.color.white)
        private val colorOrange = ContextCompat.getColor(context, android.R.color.holo_orange_light)
        private val colorGreen = ContextCompat.getColor(context, android.R.color.holo_green_light)
        private val colorYellow = colorCompat(R.color.pacman_yellow)

        private val numberPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val colonPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val cabinetPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val slingPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val bumperPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val bumperFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val targetPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val targetLitPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val flipperPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val holePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val ballPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val scoreLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val scoreValuePaint = Paint(Paint.ANTI_ALIAS_FLAG)

        private var fieldLeft = 0f
        private var fieldRight = 0f
        private var fieldTop = 0f
        private var fieldBottom = 0f
        private var shooterLaneX = 0f

        private var flipperY = 0f
        private var flipperLen = 100f
        private var leftPivotX = 0f
        private var rightPivotX = 0f

        private var leftFlipperLift = 0f
        private var rightFlipperLift = 0f
        private var leftFlipperVel = 0f
        private var rightFlipperVel = 0f

        private var holeX = 0f
        private var holeY = 0f
        private var holeRadius = 26f

        private var ballX = 0f
        private var ballY = 0f
        private var ballVx = 0f
        private var ballVy = 0f
        private var ballRadius = 13f
        private var ballScale = 1f

        private var state: BallState = BallState.PLUNGER_PULL
        private var stateTimer = 0f
        private var plungerPullProgress = 0f

        private val bumpers = mutableListOf<Bumper>()
        private val targets = mutableListOf<rpt.tool.pongclock.utils.data.Target>()

        private var leftSlingTopX = 0f
        private var leftSlingTopY = 0f
        private var leftSlingBotX = 0f
        private var leftSlingBotY = 0f
        private var leftSlingFlash = 0f

        private var rightSlingTopX = 0f
        private var rightSlingTopY = 0f
        private var rightSlingBotX = 0f
        private var rightSlingBotY = 0f
        private var rightSlingFlash = 0f

        private val numbers = arrayOf(
            floatArrayOf(0f, 0f, LW.toFloat(), 0f, LW.toFloat(), 0f, LW.toFloat(), LH.toFloat(), LW.toFloat(), LH.toFloat(), 0f, LH.toFloat(), 0f, LH.toFloat(), 0f, 0f),
            floatArrayOf(LW.toFloat(), 0f, LW.toFloat(), LH.toFloat()),
            floatArrayOf(0f, 0f, LW.toFloat(), 0f, LW.toFloat(), 0f, LW.toFloat(), LH2.toFloat(), LW.toFloat(), LH2.toFloat(), 0f, LH2.toFloat(), 0f, LH2.toFloat(), 0f, LH.toFloat(), 0f, LH.toFloat(), LW.toFloat(), LH.toFloat()),
            floatArrayOf(0f, 0f, LW.toFloat(), 0f, LW.toFloat(), 0f, LW.toFloat(), LH2.toFloat(), LW.toFloat(), LH2.toFloat(), 0f, LH2.toFloat(), LW.toFloat(), LH2.toFloat(), LW.toFloat(), LH2.toFloat(), LW.toFloat(), LH.toFloat(), 0f, LH.toFloat()),
            floatArrayOf(0f, 0f, 0f, LH2.toFloat(), 0f, LH2.toFloat(), LW.toFloat(), LH2.toFloat(), LW.toFloat(), 0f, LW.toFloat(), LH.toFloat()),
            floatArrayOf(LW.toFloat(), 0f, 0f, 0f, 0f, 0f, 0f, LH2.toFloat(), 0f, LH2.toFloat(), LW.toFloat(), LH2.toFloat(), LW.toFloat(), LH2.toFloat(), LW.toFloat(), LH.toFloat(), LW.toFloat(), LH.toFloat(), 0f, LH.toFloat()),
            floatArrayOf(LW.toFloat(), 0f, 0f, 0f, 0f, 0f, 0f, LH.toFloat(), 0f, LH.toFloat(), LW.toFloat(), LH2.toFloat(), LW.toFloat(), LH2.toFloat(), LW.toFloat(), LH2.toFloat(), LW.toFloat(), LH2.toFloat(), 0f, LH2.toFloat()),
            floatArrayOf(0f, 0f, LW.toFloat(), 0f, LW.toFloat(), 0f, LW.toFloat(), LH.toFloat()),
            floatArrayOf(0f, 0f, LW.toFloat(), 0f, LW.toFloat(), 0f, LW.toFloat(), LH.toFloat(), LW.toFloat(), LH.toFloat(), 0f, LH.toFloat(), 0f, LH.toFloat(), 0f, 0f, 0f, LH2.toFloat(), LW.toFloat(), LH2.toFloat()),
            floatArrayOf(LW.toFloat(), LH.toFloat(), LW.toFloat(), 0f, LW.toFloat(), 0f, 0f, 0f, 0f, 0f, 0f, LH2.toFloat(), 0f, LH2.toFloat(), LW.toFloat(), LH2.toFloat())
        )

        init {
            numberPaint.color = colorWhite
            numberPaint.style = Paint.Style.STROKE
            numberPaint.strokeCap = Paint.Cap.ROUND
            numberPaint.strokeJoin = Paint.Join.ROUND
            numberPaint.strokeWidth = 2f

            colonPaint.color = colorNeonCyan
            colonPaint.style = Paint.Style.FILL

            cabinetPaint.color = colorNeonCyan
            cabinetPaint.style = Paint.Style.STROKE
            cabinetPaint.strokeWidth = 5f

            guidePaint.color = colorNeonCyan
            guidePaint.style = Paint.Style.STROKE
            guidePaint.strokeWidth = 3f
            guidePaint.alpha = 150

            slingPaint.color = colorYellow
            slingPaint.style = Paint.Style.STROKE
            slingPaint.strokeWidth = 4.5f

            bumperPaint.color = colorOrange
            bumperPaint.style = Paint.Style.STROKE
            bumperPaint.strokeWidth = 4.5f

            bumperFillPaint.color = colorOrange
            bumperFillPaint.style = Paint.Style.FILL
            bumperFillPaint.alpha = 120

            targetPaint.color = colorNeonCyan
            targetPaint.style = Paint.Style.STROKE
            targetPaint.strokeWidth = 3f

            targetLitPaint.color = colorGreen
            targetLitPaint.style = Paint.Style.FILL

            flipperPaint.color = colorNeonRed
            flipperPaint.style = Paint.Style.STROKE
            flipperPaint.strokeCap = Paint.Cap.ROUND
            flipperPaint.strokeWidth = 16f

            holePaint.color = colorBg
            holePaint.style = Paint.Style.FILL

            ballPaint.color = colorWhite
            ballPaint.style = Paint.Style.FILL

            scoreLabelPaint.color = colorNeonRed
            scoreLabelPaint.typeface = Typeface.MONOSPACE
            scoreLabelPaint.textAlign = Paint.Align.CENTER

            scoreValuePaint.color = colorGreen
            scoreValuePaint.typeface = Typeface.MONOSPACE
            scoreValuePaint.textAlign = Paint.Align.CENTER

            val now = System.currentTimeMillis()
            date.time = now
            currentHours = date.hours
            currentMinutes = date.minutes
            score = 0
        }

        private fun addCurrentMillisPoints(nowMillis: Long, multiplier: Int = 1) {
            val currentMs = (nowMillis % 1000L).toInt().coerceAtLeast(1)
            score += currentMs * multiplier
        }

        fun setSurfaceSize(width: Int, height: Int) {
            pendingWidth = width
            pendingHeight = height
        }

        private fun applySurfaceSize() {
            val w = pendingWidth
            val h = pendingHeight
            if (w <= 0 || h <= 0) return

            pendingWidth = -1
            pendingHeight = -1

            canvasWidth = w
            canvasHeight = h
            canvasWidth2 = w / 2
            canvasHeight2 = h / 2

            numberScale = (w / 180f).coerceIn(3f, 8f)
            val numWidth = LW * numberScale
            val spacing = numWidth * 0.6f
            val centerGap = numWidth * 1.5f

            number2X = (canvasWidth2 - centerGap / 2 - numWidth).toInt()
            number1X = (number2X - spacing - numWidth).toInt()
            number3X = (canvasWidth2 + centerGap / 2).toInt()
            number4X = (number3X + spacing + numWidth).toInt()

            scoreLabelPaint.textSize = (h * 0.03f).coerceAtLeast(18f)
            scoreValuePaint.textSize = (h * 0.042f).coerceAtLeast(24f)

            fieldLeft = w * 0.07f
            fieldRight = w * 0.93f
            fieldTop = h * 0.15f
            fieldBottom = h * 0.91f

            ballRadius = (min(w, h) * 0.022f).coerceIn(10f, 22f)
            holeRadius = ballRadius * 1.85f

            shooterLaneX = fieldRight - ballRadius * 2.4f
            val playAreaWidth = shooterLaneX - fieldLeft
            val centerX = fieldLeft + playAreaWidth * 0.5f

            flipperY = fieldBottom - h * 0.13f
            flipperLen = (playAreaWidth * 0.24f).coerceIn(65f, 160f)

            val gapBetweenTips = ballRadius * 2.4f
            leftPivotX = centerX - gapBetweenTips * 0.5f - flipperLen * 0.92f
            rightPivotX = centerX + gapBetweenTips * 0.5f + flipperLen * 0.92f

            holeX = centerX
            holeY = flipperY + ballRadius * 2.3f

            bumpers.clear()
            val bRad = ballRadius * 1.55f
            bumpers.add(Bumper(centerX - playAreaWidth * 0.22f, fieldTop + (flipperY - fieldTop) * 0.24f, bRad))
            bumpers.add(Bumper(centerX + playAreaWidth * 0.22f, fieldTop + (flipperY - fieldTop) * 0.24f, bRad))
            bumpers.add(Bumper(centerX, fieldTop + (flipperY - fieldTop) * 0.36f, bRad * 1.15f))
            bumpers.add(Bumper(centerX, fieldTop + (flipperY - fieldTop) * 0.53f, bRad))

            targets.clear()
            val targetYPos = fieldTop + (flipperY - fieldTop) * 0.12f
            targets.add(rpt.tool.pongclock.utils.data.Target(centerX - playAreaWidth * 0.22f, targetYPos))
            targets.add(rpt.tool.pongclock.utils.data.Target(centerX, targetYPos))
            targets.add(rpt.tool.pongclock.utils.data.Target(centerX + playAreaWidth * 0.22f, targetYPos))

            val slingTopY = flipperY - flipperLen * 0.95f
            val slingBotY = flipperY - flipperLen * 0.35f
            leftSlingTopX = fieldLeft + playAreaWidth * 0.14f
            leftSlingTopY = slingTopY
            leftSlingBotX = leftPivotX - flipperLen * 0.25f
            leftSlingBotY = slingBotY

            rightSlingTopX = shooterLaneX - ballRadius * 1.4f - playAreaWidth * 0.14f
            rightSlingTopY = slingTopY
            rightSlingBotX = rightPivotX + flipperLen * 0.25f
            rightSlingBotY = slingBotY

            startPlungerSequence()
        }

        private fun resetTargets() {
            targets.forEach { it.lit = false }
        }

        private fun startPlungerSequence() {
            state = BallState.PLUNGER_PULL
            stateTimer = 0f
            plungerPullProgress = 0f
            ballScale = 1f
            ballX = shooterLaneX
            ballY = fieldBottom - ballRadius * 2.5f
            ballVx = 0f
            ballVy = 0f
            resetTargets()
        }

        fun setRunning(isRunning: Boolean) {
            running = isRunning
        }

        private fun triggerLeftFlipper() {
            leftFlipperVel = 14f
        }

        private fun triggerRightFlipper() {
            rightFlipperVel = 14f
        }

        private fun updateFlippers(dt: Float) {
            val springPull = 7.5f
            if (leftFlipperVel > 0f) {
                leftFlipperLift = min(1f, leftFlipperLift + leftFlipperVel * dt)
                leftFlipperVel = max(0f, leftFlipperVel - 28f * dt)
            } else {
                leftFlipperLift = max(0f, leftFlipperLift - springPull * dt)
            }

            if (rightFlipperVel > 0f) {
                rightFlipperLift = min(1f, rightFlipperLift + rightFlipperVel * dt)
                rightFlipperVel = max(0f, rightFlipperVel - 28f * dt)
            } else {
                rightFlipperLift = max(0f, rightFlipperLift - springPull * dt)
            }
        }

        private fun collideWithFlipper(
            pivotX: Float,
            pivotY: Float,
            dirSign: Float,
            lift: Float,
            isLeft: Boolean
        ) {
            val baseAngleDeg = if (isLeft) 24.0 else 156.0
            val liftedOffsetDeg = if (isLeft) -52.0 else 52.0
            val angleRad = Math.toRadians(baseAngleDeg + liftedOffsetDeg * lift)

            val tipX = pivotX + cos(angleRad).toFloat() * flipperLen
            val tipY = pivotY + sin(angleRad).toFloat() * flipperLen

            val segX = tipX - pivotX
            val segY = tipY - pivotY
            val segLenSq = max(1f, segX * segX + segY * segY)
            val t = (((ballX - pivotX) * segX + (ballY - pivotY) * segY) / segLenSq).coerceIn(0f, 1f)

            val closestX = pivotX + segX * t
            val closestY = pivotY + segY * t

            val dx = ballX - closestX
            val dy = ballY - closestY
            val dist = hypot(dx, dy)
            val hitRadius = ballRadius + 8f

            if (dist < hitRadius && dist > 0.0001f) {
                val nx = dx / dist
                val ny = dy / dist
                ballX = closestX + nx * (hitRadius + 1f)
                ballY = closestY + ny * (hitRadius + 1f)

                val kickBoost = if (lift > 0.25f) 1.35f else 0.9f
                val baseSpeed = max(hypot(ballVx, ballVy), canvasHeight * 0.58f) * kickBoost
                val inwardBias = dirSign * 0.35f + (t - 0.5f) * 0.4f

                ballVx = (nx * 0.65f + inwardBias) * baseSpeed
                ballVy = -max(kotlin.math.abs(ny * baseSpeed), canvasHeight * 0.52f)
            }
        }

        private fun collideWithSegment(
            ax: Float,
            ay: Float,
            bx: Float,
            by: Float,
            boost: Float,
            onHit: () -> Unit
        ) {
            val vx = bx - ax
            val vy = by - ay
            val lenSq = max(1f, vx * vx + vy * vy)
            val t = (((ballX - ax) * vx + (ballY - ay) * vy) / lenSq).coerceIn(0f, 1f)
            val cx = ax + vx * t
            val cy = ay + vy * t
            val dx = ballX - cx
            val dy = ballY - cy
            val dist = hypot(dx, dy)
            val minDist = ballRadius + 5f
            if (dist < minDist && dist > 0.0001f) {
                val nx = dx / dist
                val ny = dy / dist
                ballX = cx + nx * (minDist + 1f)
                ballY = cy + ny * (minDist + 1f)
                val speed = max(hypot(ballVx, ballVy) * boost, canvasHeight * 0.52f)
                ballVx = nx * speed
                ballVy = ny * speed
                onHit()
            }
        }

        private fun updatePhysics(deltaMillis: Long) {
            val now = System.currentTimeMillis()
            date.time = now

            if (currentMinutes != date.minutes || currentHours != date.hours) {
                currentHours = date.hours
                currentMinutes = date.minutes
                score = 0
                if (state != BallState.MINUTE_DRAIN && state != BallState.IN_HOLE) {
                    state = BallState.MINUTE_DRAIN
                    stateTimer = 0f
                }
            }

            val dt = (deltaMillis / 1000f).coerceAtMost(0.05f)
            updateFlippers(dt)

            bumpers.forEach { b ->
                if (b.flash > 0f) b.flash = max(0f, b.flash - dt * 4f)
            }
            if (leftSlingFlash > 0f) leftSlingFlash = max(0f, leftSlingFlash - dt * 4.5f)
            if (rightSlingFlash > 0f) rightSlingFlash = max(0f, rightSlingFlash - dt * 4.5f)

            when (state) {
                BallState.PLUNGER_PULL -> {
                    stateTimer += dt
                    plungerPullProgress = min(1f, stateTimer / 0.45f)
                    ballY = fieldBottom - ballRadius * 2.5f + plungerPullProgress * (ballRadius * 1.4f)
                    if (stateTimer >= 0.45f) {
                        state = BallState.PLUNGER_LAUNCH
                        ballVy = -(canvasHeight * 1.05f).coerceAtLeast(680f)
                        ballVx = 0f
                    }
                }

                BallState.PLUNGER_LAUNCH -> {
                    ballY += ballVy * dt
                    if (ballY <= fieldTop + ballRadius * 2.2f) {
                        ballY = fieldTop + ballRadius * 2.2f
                        state = BallState.IN_PLAY
                        ballVx = -(canvasWidth * 0.36f).coerceAtLeast(220f)
                        ballVy = (canvasHeight * 0.18f).coerceAtLeast(120f)
                    }
                }

                BallState.IN_PLAY -> {
                    val gravity = (canvasHeight * 0.42f).coerceAtLeast(240f)
                    ballVy += gravity * dt
                    ballX += ballVx * dt
                    ballY += ballVy * dt

                    if (ballVy > 0f && ballY > flipperY - flipperLen * 1.2f && ballY < flipperY + ballRadius * 2f) {
                        val centerSplit = (leftPivotX + rightPivotX) * 0.5f
                        if (ballX < centerSplit && ballX > leftPivotX - ballRadius * 2f) {
                            triggerLeftFlipper()
                        } else if (ballX >= centerSplit && ballX < rightPivotX + ballRadius * 2f) {
                            triggerRightFlipper()
                        }
                    }

                    if (ballY - ballRadius < fieldTop) {
                        ballY = fieldTop + ballRadius
                        ballVy = kotlin.math.abs(ballVy) * 0.92f
                    }
                    if (ballX - ballRadius < fieldLeft) {
                        ballX = fieldLeft + ballRadius
                        ballVx = kotlin.math.abs(ballVx) * 0.92f
                    }

                    val dividerTop = fieldTop + (fieldBottom - fieldTop) * 0.25f
                    val dividerX = shooterLaneX - ballRadius * 1.35f
                    if (ballY > dividerTop && ballX + ballRadius > dividerX) {
                        ballX = dividerX - ballRadius
                        ballVx = -kotlin.math.abs(ballVx) * 0.9f
                    } else if (ballX + ballRadius > fieldRight) {
                        ballX = fieldRight - ballRadius
                        ballVx = -kotlin.math.abs(ballVx) * 0.9f
                    }

                    // Target superiori: assegnano punti in base al millesimo corrente solo quando si accendono
                    targets.forEach { t ->
                        if (!t.lit && hypot(ballX - t.x, ballY - t.y) < ballRadius * 1.6f) {
                            t.lit = true
                            addCurrentMillisPoints(now)
                        }
                    }
                    if (targets.isNotEmpty() && targets.all { it.lit }) {
                        resetTargets()
                        bumpers.forEach { it.flash = 1f }
                        addCurrentMillisPoints(now, multiplier = 2)
                    }

                    // Slingshot: assegnano punti all'impatto
                    collideWithSegment(leftSlingTopX, leftSlingTopY, leftSlingBotX, leftSlingBotY, 1.15f) {
                        leftSlingFlash = 1f
                        triggerLeftFlipper()
                        addCurrentMillisPoints(now)
                    }
                    collideWithSegment(rightSlingTopX, rightSlingTopY, rightSlingBotX, rightSlingBotY, 1.15f) {
                        rightSlingFlash = 1f
                        triggerRightFlipper()
                        addCurrentMillisPoints(now)
                    }

                    val guideTopY = flipperY - flipperLen * 0.85f
                    if (ballY in guideTopY..flipperY) {
                        val tGuide = ((ballY - guideTopY) / max(1f, flipperY - guideTopY)).coerceIn(0f, 1f)
                        val leftGuideX = fieldLeft + tGuide * (leftPivotX - fieldLeft)
                        if (ballX - ballRadius < leftGuideX) {
                            ballX = leftGuideX + ballRadius
                            ballVx = max(kotlin.math.abs(ballVx) * 0.85f, canvasWidth * 0.14f)
                        }
                    }

                    // Bumper: assegnano punti all'impatto
                    bumpers.forEach { b ->
                        val dx = ballX - b.x
                        val dy = ballY - b.y
                        val dist = hypot(dx, dy)
                        val minDist = ballRadius + b.radius
                        if (dist < minDist && dist > 0.001f) {
                            val nx = dx / dist
                            val ny = dy / dist
                            ballX = b.x + nx * (minDist + 1.5f)
                            ballY = b.y + ny * (minDist + 1.5f)
                            val bounceSpeed = max(hypot(ballVx, ballVy) * 1.05f, canvasHeight * 0.48f)
                            ballVx = nx * bounceSpeed
                            ballVy = ny * bounceSpeed
                            b.flash = 1f
                            addCurrentMillisPoints(now)
                        }
                    }

                    collideWithFlipper(leftPivotX, flipperY, +1f, leftFlipperLift, isLeft = true)
                    collideWithFlipper(rightPivotX, flipperY, -1f, rightFlipperLift, isLeft = false)

                    if (ballY - ballRadius > fieldBottom) {
                        startPlungerSequence()
                    }
                }

                BallState.MINUTE_DRAIN -> {
                    triggerLeftFlipper()
                    triggerRightFlipper()
                    val dx = holeX - ballX
                    val dy = holeY - ballY
                    val dist = hypot(dx, dy)
                    val pullSpeed = max(canvasWidth * 0.7f, 420f)
                    if (dist > 5f) {
                        ballX += (dx / dist) * pullSpeed * dt
                        ballY += (dy / dist) * pullSpeed * dt
                    } else {
                        ballX = holeX
                        ballY = holeY
                        state = BallState.IN_HOLE
                        stateTimer = 0f
                    }
                }

                BallState.IN_HOLE -> {
                    stateTimer += dt
                    ballScale = max(0.05f, 1f - (stateTimer / 0.5f))
                    if (stateTimer >= 0.5f) {
                        startPlungerSequence()
                    }
                }
            }
        }

        private fun drawFlipper(canvas: Canvas, pivotX: Float, pivotY: Float, lift: Float, isLeft: Boolean) {
            val baseAngleDeg = if (isLeft) 24.0 else 156.0
            val liftedOffsetDeg = if (isLeft) -52.0 else 52.0
            val angleRad = Math.toRadians(baseAngleDeg + liftedOffsetDeg * lift)

            val tipX = pivotX + cos(angleRad).toFloat() * flipperLen
            val tipY = pivotY + sin(angleRad).toFloat() * flipperLen

            canvas.drawLine(pivotX, pivotY, tipX, tipY, flipperPaint)
            canvas.drawCircle(pivotX, pivotY, 9f, bumperPaint)
        }

        private fun drawPinballTable(canvas: Canvas) {
            val labelY = canvasHeight * 0.055f
            val valueY = labelY + scoreValuePaint.textSize + 6f
            canvas.drawText("SCORE", canvasWidth2.toFloat(), labelY, scoreLabelPaint)
            canvas.drawText(score.toString(), canvasWidth2.toFloat(), valueY, scoreValuePaint)

            canvas.drawRoundRect(fieldLeft, fieldTop, fieldRight, fieldBottom, 28f, 28f, cabinetPaint)

            val dividerTop = fieldTop + (fieldBottom - fieldTop) * 0.25f
            val dividerX = shooterLaneX - ballRadius * 1.35f
            canvas.drawLine(dividerX, dividerTop, dividerX, fieldBottom - 16f, guidePaint)

            val guideTopY = flipperY - flipperLen * 0.85f
            canvas.drawLine(fieldLeft + 8f, guideTopY, leftPivotX, flipperY, guidePaint)

            val tHalfW = ballRadius * 1.1f
            val tHalfH = ballRadius * 0.45f
            targets.forEach { t ->
                if (t.lit) {
                    canvas.drawRect(t.x - tHalfW, t.y - tHalfH, t.x + tHalfW, t.y + tHalfH, targetLitPaint)
                }
                canvas.drawRect(t.x - tHalfW, t.y - tHalfH, t.x + tHalfW, t.y + tHalfH, targetPaint)
            }

            if (leftSlingFlash > 0f) {
                canvas.drawLine(leftSlingTopX, leftSlingTopY, leftSlingBotX, leftSlingBotY, bumperPaint)
            }
            canvas.drawLine(leftSlingTopX, leftSlingTopY, leftSlingBotX, leftSlingBotY, slingPaint)
            canvas.drawLine(leftSlingTopX, leftSlingTopY, leftSlingTopX, leftSlingBotY, guidePaint)

            if (rightSlingFlash > 0f) {
                canvas.drawLine(rightSlingTopX, rightSlingTopY, rightSlingBotX, rightSlingBotY, bumperPaint)
            }
            canvas.drawLine(rightSlingTopX, rightSlingTopY, rightSlingBotX, rightSlingBotY, slingPaint)
            canvas.drawLine(rightSlingTopX, rightSlingTopY, rightSlingTopX, rightSlingBotY, guidePaint)

            bumpers.forEach { b ->
                if (b.flash > 0f) {
                    canvas.drawCircle(b.x, b.y, b.radius * (1f + b.flash * 0.25f), bumperFillPaint)
                }
                canvas.drawCircle(b.x, b.y, b.radius, bumperPaint)
                canvas.drawCircle(b.x, b.y, b.radius * 0.4f, guidePaint)
            }

            canvas.drawCircle(holeX, holeY, holeRadius, holePaint)
            canvas.drawCircle(holeX, holeY, holeRadius, cabinetPaint)

            drawFlipper(canvas, leftPivotX, flipperY, leftFlipperLift, isLeft = true)
            drawFlipper(canvas, rightPivotX, flipperY, rightFlipperLift, isLeft = false)

            val plungerTop = fieldBottom - ballRadius * 1.1f + plungerPullProgress * (ballRadius * 1.4f)
            canvas.drawLine(shooterLaneX - 14f, plungerTop, shooterLaneX + 14f, plungerTop, bumperPaint)
            canvas.drawLine(shooterLaneX, plungerTop, shooterLaneX, fieldBottom - 8f, guidePaint)

            canvas.withSave {
                scale(ballScale, ballScale, ballX, ballY)
                canvas.drawCircle(ballX, ballY, ballRadius, ballPaint)
            }
        }

        private fun drawNum(canvas: Canvas, x: Int, n: Int, centerY: Float) {
            canvas.withSave {
                val numHeight = LH * numberScale
                translate(x.toFloat(), centerY - numHeight / 2)
                scale(numberScale, numberScale)
                drawLines(numbers[n], numberPaint)
            }
        }

        private fun doDraw(canvas: Canvas) {
            canvas.drawColor(colorBg)
            val tick = System.currentTimeMillis()

            drawPinballTable(canvas)

            val clockCenterY = canvasHeight2 * 0.88f
            drawNum(canvas, number1X, currentHours / 10, clockCenterY)
            drawNum(canvas, number2X, currentHours % 10, clockCenterY)

            val alphaPulse = ((sin(tick * 0.005) + 1) * 127).toInt().coerceIn(40, 255)
            colonPaint.alpha = alphaPulse
            val colonRadius = numberScale * 1.2f
            canvas.drawCircle(canvasWidth2.toFloat(), clockCenterY - LH * numberScale * 0.15f, colonRadius, colonPaint)
            canvas.drawCircle(canvasWidth2.toFloat(), clockCenterY + LH * numberScale * 0.15f, colonRadius, colonPaint)

            drawNum(canvas, number3X, currentMinutes / 10, clockCenterY)
            drawNum(canvas, number4X, currentMinutes % 10, clockCenterY)
        }

        override fun run() {
            var lastFrameTime = System.currentTimeMillis()
            while (running && !isInterrupted) {
                try {
                    val now = System.currentTimeMillis()
                    val delta = now - lastFrameTime
                    if (delta >= 16) {
                        lastFrameTime = now
                        applySurfaceSize()
                        if (canvasWidth > 0 && canvasHeight > 0 && running) {
                            var c: Canvas? = null
                            try {
                                c = surfaceHolder.lockCanvas()
                                if (c != null && running) {
                                    updatePhysics(delta)
                                    doDraw(c)
                                }
                            } finally {
                                if (c != null) {
                                    try {
                                        surfaceHolder.unlockCanvasAndPost(c)
                                    } catch (_: Throwable) {
                                    }
                                }
                            }
                        }
                    } else {
                        sleep(2)
                    }
                } catch (_: InterruptedException) {
                    break
                }
            }
        }
    }

    init {
        holder.addCallback(this)
        isFocusable = false
        isClickable = false
    }

    override fun surfaceChanged(h: SurfaceHolder, format: Int, w: Int, height: Int) {
        thread?.setSurfaceSize(w, height)
    }

    override fun surfaceCreated(h: SurfaceHolder) {
        thread = FlipperPongThread(h)
        thread?.setRunning(true)
        thread?.start()
    }

    override fun surfaceDestroyed(h: SurfaceHolder) {
        var retry = true
        thread?.setRunning(false)
        thread?.interrupt()

        while (retry) {
            try {
                thread?.join(100)
                retry = false
            } catch (_: InterruptedException) {
                retry = false
            }
        }
        thread = null
    }

    companion object {
        const val LW = 15
        const val LH = 26
        const val LH2 = LH / 2
    }
}