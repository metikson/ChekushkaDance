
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
import kotlin.math.sin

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
    private var carryTilt = 0f

    override fun onCreate() {
        super.onCreate()

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        params = WindowManager.LayoutParams(
            230,
            330,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 70
            y = 240
        }

        val image = ImageView(this).apply {
            setImageResource(R.drawable.avatar)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Танцующая Чекушка"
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

                    carryTilt = 0f

                    startCarryAnimation(view)

                    true
                }

                MotionEvent.ACTION_MOVE -> {

                    val dx = (event.rawX - downX).toInt()
                    val dy = (event.rawY - downY).toInt()

                    params.x = startX + dx
                    params.y = startY + dy

                    val velocity = event.rawX - lastX
                    lastX = event.rawX

                    carryTilt = (velocity * 0.30f)
                        .coerceIn(-35f, 35f)

                    windowManager.updateViewLayout(view, params)

                    true
                }

                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_CANCEL -> {

                    dragging = false

                    carriedAnimator?.cancel()
                    carriedAnimator = null

                    // Приземление с пружинящим эффектом
                    view.animate()
                        .translationY(-18f)
                        .scaleX(1.10f)
                        .scaleY(0.88f)
                        .rotation(0f)
                        .setDuration(140)
                        .withEndAction {

                            view.animate()
                                .translationY(0f)
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(230)
                                .withEndAction {
                                    startIdle(view)
                                }
                                .start()
                        }
                        .start()

                    true
                }

                else -> false
            }
        }

        windowManager.addView(image, params)

        startIdle(image)
    }

    // Постоянный танец в обычном состоянии
    private fun startIdle(view: View) {

        stopIdle()

        idleAnimator = ValueAnimator.ofFloat(0f, 360f).apply {

            duration = 650

            repeatCount = ValueAnimator.INFINITE

            interpolator = LinearInterpolator()

            addUpdateListener {

                if (!dragging) {

                    val angle = it.animatedValue as Float

                    val wave = sin(Math.toRadians(angle.toDouble())).toFloat()

                    val wave2 = sin(
                        Math.toRadians((angle * 2).toDouble())
                    ).toFloat()

                    // Подпрыгивание
                    view.translationY = wave * 16f

                    // Танцевальные наклоны
                    view.rotation = wave2 * 12f

                    // Пружинящее тело
                    view.scaleX = 1f + wave * 0.07f

                    view.scaleY = 1f - wave * 0.06f
                }
            }

            start()
        }
    }

    // Персонажа уносит пальцем
    private fun startCarryAnimation(view: View) {

        carriedAnimator?.cancel()

        carriedAnimator = ValueAnimator.ofFloat(0f, 360f).apply {

            duration = 320

            repeatCount = ValueAnimator.INFINITE

            interpolator = LinearInterpolator()

            addUpdateListener {

                val angle = it.animatedValue as Float

                val wave = sin(
                    Math.toRadians(angle.toDouble())
                ).toFloat()

                val wave2 = sin(
                    Math.toRadians((angle * 1.5).toDouble())
                ).toFloat()

                // Болтается вверх-вниз
                view.translationY = wave * 13f

                // Вращается при переносе
                view.rotation = carryTilt + wave2 * 12f

                // Деформация при движении
                view.scaleX = 1f + wave * 0.06f

                view.scaleY = 1f - wave * 0.05f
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

            if (it.isAttachedToWindow) {
                windowManager.removeView(it)
            }
        }

        character = null

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
