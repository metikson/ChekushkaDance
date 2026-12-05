
package com.example.chekushkadance

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.animation.ValueAnimator
import android.view.animation.LinearInterpolator
import kotlin.math.sin

class FloatingCharacterService : Service() {

    private lateinit var wm: WindowManager
    private lateinit var params: WindowManager.LayoutParams
    private lateinit var root: FrameLayout

    private lateinit var head: ImageView
    private lateinit var torso: ImageView
    private lateinit var armLeft: ImageView
    private lateinit var armRight: ImageView
    private lateinit var legLeft: ImageView
    private lateinit var legRight: ImageView

    private var animator: ValueAnimator? = null
    private var dragging = false
    private var phase = 0f

    private var downX = 0f
    private var downY = 0f
    private var startX = 0
    private var startY = 0
    private var lastX = 0f
    private var lastTime = 0L
    private var velocityX = 0f

    private val dp = 1f

    override fun onCreate() {
        super.onCreate()

        wm = getSystemService(WINDOW_SERVICE) as WindowManager

        val density = resources.displayMetrics.density
        val width = (230 * density).toInt()
        val height = (330 * density).toInt()

        params = WindowManager.LayoutParams(
            width,
            height,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 70
            y = 240
        }

        root = FrameLayout(this)

        fun addLayer(resource: Int): ImageView {
            return ImageView(this).apply {
                setImageResource(resource)
                scaleType = ImageView.ScaleType.FIT_XY
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
                root.addView(this)
            }
        }

        // Ноги располагаются позади корпуса
        legLeft = addLayer(R.drawable.rig_leg_left)
        legRight = addLayer(R.drawable.rig_leg_right)

        torso = addLayer(R.drawable.rig_torso)

        armLeft = addLayer(R.drawable.rig_arm_left)
        armRight = addLayer(R.drawable.rig_arm_right)

        head = addLayer(R.drawable.rig_head)

        root.post {
            val w = root.width.toFloat()
            val h = root.height.toFloat()

            // Точки вращения отдельных частей
            armLeft.pivotX = w * 0.30f
            armLeft.pivotY = h * 0.49f

            armRight.pivotX = w * 0.70f
            armRight.pivotY = h * 0.49f

            legLeft.pivotX = w * 0.43f
            legLeft.pivotY = h * 0.75f

            legRight.pivotX = w * 0.57f
            legRight.pivotY = h * 0.75f

            head.pivotX = w * 0.5f
            head.pivotY = h * 0.38f

            torso.pivotX = w * 0.5f
            torso.pivotY = h * 0.55f
        }

        root.setOnTouchListener { view, event ->

            when (event.action) {

                MotionEvent.ACTION_DOWN -> {
                    dragging = true
                    animator?.cancel()

                    downX = event.rawX
                    downY = event.rawY
                    startX = params.x
                    startY = params.y
                    lastX = event.rawX
                    lastTime = event.eventTime
                    velocityX = 0f

                    startAnimation()
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downX).toInt()
                    val dy = (event.rawY - downY).toInt()

                    val dt = (event.eventTime - lastTime).coerceAtLeast(1)
                    velocityX = (event.rawX - lastX) / dt * 16f

                    lastX = event.rawX
                    lastTime = event.eventTime

                    val screenW = resources.displayMetrics.widthPixels
                    val screenH = resources.displayMetrics.heightPixels

                    params.x = (startX + dx).coerceIn(
                        0, (screenW - params.width).coerceAtLeast(0)
                    )

                    params.y = (startY + dy).coerceIn(
                        0, (screenH - params.height).coerceAtLeast(0)
                    )

                    wm.updateViewLayout(view, params)
                    true
                }

                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_CANCEL -> {

                    dragging = false
                    animator?.cancel()

                    settle()

                    true
                }

                else -> false
            }
        }

        wm.addView(root, params)

        startAnimation()
    }

    private fun startAnimation() {
        animator?.cancel()

        animator = ValueAnimator.ofFloat(0f, 360f).apply {
            duration = if (dragging) 420L else 1000L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()

            addUpdateListener {
                val a = Math.toRadians(it.animatedValue as Float)

                val wave = sin(a).toFloat()
                val wave2 = sin(a * 2).toFloat()
                val wave3 = sin(a * 1.5).toFloat()

                if (!dragging) {

                    // Корпус и голова
                    torso.translationY = wave * 3f
                    torso.rotation = wave2 * 1.5f

                    head.rotation = wave * 2.5f
                    head.translationY = wave * 2f

                    // Независимые движения рук
                    armLeft.rotation = wave2 * 13f
                    armRight.rotation = -wave2 * 13f

                    armLeft.translationY = wave * 2f
                    armRight.translationY = -wave * 2f

                    // Независимые движения ног
                    legLeft.rotation = wave3 * 9f
                    legRight.rotation = -wave3 * 9f

                    legLeft.translationY = (wave3 * 3f).coerceIn(-3f, 3f)
                    legRight.translationY = (-wave3 * 3f).coerceIn(-3f, 3f)

                } else {

                    // Эффект, будто персонажа уносят
                    val swing = (velocityX * 0.12f).coerceIn(-12f, 12f)

                    torso.rotation = swing + wave * 2f

                    head.rotation = -swing * 0.35f

                    armLeft.rotation = -25f + wave2 * 10f
                    armRight.rotation = 25f - wave2 * 10f

                    legLeft.rotation = 18f + wave3 * 8f
                    legRight.rotation = -18f - wave3 * 8f

                    armLeft.translationY = wave * 3f
                    armRight.translationY = -wave * 3f

                    legLeft.translationY = wave2 * 3f
                    legRight.translationY = -wave2 * 3f
                }
            }

            start()
        }
    }

    private fun settle() {
        val parts = listOf(
            head, torso, armLeft, armRight, legLeft, legRight
        )

        parts.forEach { part ->
            part.animate().cancel()
            part.animate()
                .rotation(0f)
                .translationX(0f)
                .translationY(0f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(220)
                .start()
        }

        root.animate()
            .scaleX(0.96f)
            .scaleY(1.04f)
            .setDuration(100)
            .withEndAction {
                root.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(180)
                    .withEndAction {
                        startAnimation()
                    }
                    .start()
            }
            .start()
    }

    override fun onDestroy() {
        animator?.cancel()

        if (::root.isInitialized && root.isAttachedToWindow) {
            wm.removeView(root)
        }

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
