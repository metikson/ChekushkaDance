package com.example.chekushkadance

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.animation.ValueAnimator
import android.view.animation.LinearInterpolator
import kotlin.math.abs

class FloatingCharacterService : Service() {
    private lateinit var windowManager: WindowManager
    private var character: ImageView? = null
    private lateinit var params: WindowManager.LayoutParams
    private var idleAnimator: ValueAnimator? = null
    private var carriedAnimator: ValueAnimator? = null
    private var dragging = false
    private var downX = 0f
    private var downY = 0f
    private var startX = 0
    private var startY = 0
    private var lastX = 0f

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        params = WindowManager.LayoutParams(
            230, 330,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 70
            y = 240
        }
        val image = ImageView(this).apply {
            setImageResource(R.drawable.avatar)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Перетаскиваемый танцующий персонаж"
        }
        character = image
        image.setOnTouchListener { view, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    dragging = true
                    stopIdle()
                    downX = event.rawX
                    downY = event.rawY
                    lastX = event.rawX
                    startX = params.x
                    startY = params.y
                    startCarryAnimation(view)
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downX).toInt()
                    val dy = (event.rawY - downY).toInt()
                    params.x = startX + dx
                    params.y = startY + dy
                    val velocityLike = event.rawX - lastX
                    lastX = event.rawX
                    view.rotation = (velocityLike * 0.18f).coerceIn(-28f, 28f)
                    windowManager.updateViewLayout(view, params)
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    dragging = false
                    carriedAnimator?.cancel()
                    view.animate().rotation(0f).setDuration(220).start()
                    startIdle(view)
                    true
                }
                else -> false
            }
        }
        windowManager.addView(image, params)
        startIdle(image)
    }

    private fun startIdle(view: View) {
        stopIdle()
        idleAnimator = ValueAnimator.ofFloat(-1f, 1f).apply {
            duration = 850
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = LinearInterpolator()
            addUpdateListener {
                if (!dragging) {
                    val t = it.animatedValue as Float
                    view.translationY = t * 9f
                    view.rotation = t * 5f
                    view.scaleX = 1f + abs(t) * 0.025f
                    view.scaleY = 1f - abs(t) * 0.018f
                }
            }
            start()
        }
    }

    private fun startCarryAnimation(view: View) {
        carriedAnimator?.cancel()
        carriedAnimator = ValueAnimator.ofFloat(-1f, 1f).apply {
            duration = 260
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = LinearInterpolator()
            addUpdateListener {
                val t = it.animatedValue as Float
                view.translationY = t * 12f
                view.scaleX = 1f + abs(t) * 0.04f
                view.scaleY = 1f - abs(t) * 0.03f
            }
            start()
        }
    }

    private fun stopIdle() {
        idleAnimator?.cancel()
        idleAnimator = null
    }

    override fun onDestroy() {
        stopIdle()
        carriedAnimator?.cancel()
        character?.let {
            if (it.isAttachedToWindow) windowManager.removeView(it)
        }
        character = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
