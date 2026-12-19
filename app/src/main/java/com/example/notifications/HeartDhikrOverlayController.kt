package com.example.notifications

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.example.R

/**
 * Strictly OPTIONAL floating side banner over other apps (used ONLY if user enables it AND grants SYSTEM_ALERT_WINDOW).
 * Non-focusable and non-modal so it never blocks screen touches or interrupts other apps.
 * Single-tap dismisses immediately. Never stacks over an existing banner.
 */
object HeartDhikrOverlayController {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var currentView: View? = null
    private var currentWm: WindowManager? = null
    private var autoDismissRunnable: Runnable? = null

    fun canDrawOverlays(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }
    }

    fun show(
        context: Context,
        dhikrText: String,
        side: String, // "right" or "left"
        durationSeconds: Int
    ): Boolean {
        if (!canDrawOverlays(context)) return false
        val appCtx = context.applicationContext
        mainHandler.post {
            dismissInternal()
            try {
                val wm = appCtx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                val density = appCtx.resources.displayMetrics.density
                val maxWidthPx = (appCtx.resources.displayMetrics.widthPixels * 0.84f).toInt()

                val card = LinearLayout(appCtx).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding((18 * density).toInt(), (12 * density).toInt(), (18 * density).toInt(), (12 * density).toInt())
                    background = GradientDrawable().apply {
                        cornerRadius = 18 * density
                        setColor(Color.parseColor("#EC072E24"))
                        setStroke((1.5f * density).toInt(), Color.parseColor("#C9A23F"))
                    }
                    elevation = 10 * density
                }

                val amiri: Typeface = ResourcesCompat.getFont(appCtx, R.font.amiri) ?: Typeface.SERIF
                val tv = TextView(appCtx).apply {
                    text = dhikrText
                    setTextColor(Color.parseColor("#FAF6EC"))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
                    typeface = amiri
                    gravity = Gravity.CENTER
                    maxWidth = maxWidthPx - (36 * density).toInt()
                }
                card.addView(tv)

                card.setOnClickListener { dismiss() }

                val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                } else {
                    @Suppress("DEPRECATION")
                    WindowManager.LayoutParams.TYPE_PHONE
                }

                val lp = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    type,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT
                ).apply {
                    gravity = (if (side == "left") Gravity.LEFT else Gravity.RIGHT) or Gravity.TOP
                    x = (10 * density).toInt()
                    y = (110 * density).toInt()
                }

                val startOffset = (if (side == "left") -320f else 320f) * density
                card.translationX = startOffset
                card.alpha = 0f

                wm.addView(card, lp)
                currentView = card
                currentWm = wm

                card.animate()
                    .translationX(0f)
                    .alpha(1f)
                    .setDuration(380L)
                    .start()

                val runnable = Runnable { dismissWithAnimation(side, density) }
                autoDismissRunnable = runnable
                mainHandler.postDelayed(runnable, (durationSeconds.coerceIn(3, 15)) * 1000L)
            } catch (_: Exception) {
                dismissInternal()
            }
        }
        return true
    }

    fun dismiss() {
        mainHandler.post { dismissInternal() }
    }

    private fun dismissWithAnimation(side: String, density: Float) {
        val v = currentView ?: return
        val exitOffset = (if (side == "left") -320f else 320f) * density
        v.animate()
            .translationX(exitOffset)
            .alpha(0f)
            .setDuration(280L)
            .setListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    dismissInternal()
                }
            })
            .start()
    }

    private fun dismissInternal() {
        autoDismissRunnable?.let { mainHandler.removeCallbacks(it) }
        autoDismissRunnable = null
        val v = currentView
        val wm = currentWm
        currentView = null
        currentWm = null
        if (v != null && wm != null) {
            try {
                wm.removeView(v)
            } catch (_: Exception) {
            }
        }
    }
}
