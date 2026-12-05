
package com.example.chekushkadance

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private val requestOverlay = 710

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(36, 36, 36, 36)
        }

        layout.addView(TextView(this).apply {
            text = "ChekushkaDance\n\nПерсонаж танцует на экране. Зажми его и перетаскивай — он будет наклоняться и болтаться, будто его уносит. Отпусти — снова начнёт танцевать."
            textSize = 18f
            gravity = Gravity.CENTER
        })

        layout.addView(Button(this).apply {
            text = "Разрешить поверх других приложений"

            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                    startActivityForResult(intent, requestOverlay)
                } else {
                    startCharacter()
                }
            }
        })

        layout.addView(Button(this).apply {
            text = "Показать / запустить персонажа"

            setOnClickListener {
                if (Settings.canDrawOverlays(this@MainActivity)) {
                    startCharacter()
                } else {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                    startActivityForResult(intent, requestOverlay)
                }
            }
        })

        layout.addView(Button(this).apply {
            text = "Убрать персонажа"

            setOnClickListener {
                stopService(
                    Intent(
                        this@MainActivity,
                        FloatingCharacterService::class.java
                    )
                )
            }
        })

        setContentView(layout)
    }

    private fun startCharacter() {
        startService(
            Intent(this, FloatingCharacterService::class.java)
        )
    }

    @Deprecated("Legacy callback kept for simple setup")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == requestOverlay &&
            Settings.canDrawOverlays(this)
        ) {
            startCharacter()
        }
    }
}
