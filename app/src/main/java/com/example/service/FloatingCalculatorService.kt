package com.example.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.ExpressionEvaluator
import com.example.ui.theme.DarkOnPrimary
import com.example.ui.theme.DarkOnPrimaryContainer
import com.example.ui.theme.DarkOnSurface
import com.example.ui.theme.DarkOnSurfaceVariant
import com.example.ui.theme.DarkOutlineVariant
import com.example.ui.theme.DarkPrimary
import com.example.ui.theme.DarkPrimaryContainer
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceContainerLow
import com.example.ui.theme.LightOnPrimary
import com.example.ui.theme.LightOnPrimaryContainer
import com.example.ui.theme.LightOnSurface
import com.example.ui.theme.LightOnSurfaceVariant
import com.example.ui.theme.LightOutlineVariant
import com.example.ui.theme.LightPrimary
import com.example.ui.theme.LightPrimaryContainer
import com.example.ui.theme.LightSurface
import com.example.ui.theme.LightSurfaceContainerLow
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * System-wide floating mini calculator overlay service.
 * Keeps a compact, draggable, fully working green-themed calculator floating on top of
 * other apps while the main app sits in the background.
 */
class FloatingCalculatorService : Service() {

    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private var expressionTextView: TextView? = null
    private var displayTextView: TextView? = null
    private var displayScrollView: HorizontalScrollView? = null

    private var expression: String = ""
    private var mainDisplay: String = "0"
    private var justEvaluated: Boolean = false
    private var isDarkMode: Boolean = false
    private var isDegreeMode: Boolean = true
    private var opacityStep: Int = 0

    private val operators = setOf('+', '−', '×', '÷', '^')
    private val opacityLevels = floatArrayOf(1.0f, 0.80f, 0.60f)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundNotification()

        val incomingExpr = intent?.getStringExtra(EXTRA_EXPRESSION)
        val incomingDisplay = intent?.getStringExtra(EXTRA_DISPLAY)
        val incomingJustEval = intent?.getBooleanExtra(EXTRA_JUST_EVALUATED, false)
        val incomingDark = intent?.getBooleanExtra(EXTRA_IS_DARK, false)
        val incomingDegree = intent?.getBooleanExtra(EXTRA_IS_DEGREE, true)

        val themeChanged = incomingDark != null && incomingDark != isDarkMode && overlayView != null
        if (incomingExpr != null) expression = incomingExpr
        if (!incomingDisplay.isNullOrBlank()) mainDisplay = incomingDisplay
        if (incomingJustEval != null) justEvaluated = incomingJustEval
        if (incomingDark != null) isDarkMode = incomingDark
        if (incomingDegree != null) isDegreeMode = incomingDegree

        if (overlayView == null || themeChanged) {
            removeOverlaySafely()
            showOverlay()
        } else {
            refreshDisplay()
        }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        removeOverlaySafely()
        super.onDestroy()
    }

    private fun startForegroundNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.overlay_notif_channel),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                setShowBadge(false)
            }
            manager?.createNotificationChannel(channel)
        }

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_SYNC_BACK, true)
            putExtra(EXTRA_EXPRESSION, expression)
            putExtra(EXTRA_DISPLAY, mainDisplay)
            putExtra(EXTRA_JUST_EVALUATED, justEvaluated)
        }
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, FloatingCalculatorService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_floating_calc_notif)
            .setContentTitle(getString(R.string.overlay_notif_title))
            .setContentText(getString(R.string.overlay_notif_text))
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setColor(LightPrimary.toArgb())
            .setContentIntent(openPending)
            .addAction(0, getString(R.string.overlay_notif_close), stopPending)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showOverlay() {
        val wm = windowManager ?: return
        val metrics = resources.displayMetrics
        val screenWidth = metrics.widthPixels
        val screenHeight = metrics.heightPixels
        val cardWidthPx = minOf(dp(276), (screenWidth * 0.80f).roundToInt())

        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            cardWidthPx,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = ((screenWidth - cardWidthPx) / 2).coerceAtLeast(dp(12))
            y = (screenHeight * 0.22f).roundToInt().coerceAtLeast(dp(48))
        }
        layoutParams = params

        val root = buildFloatingCalculatorView(params, wm)
        overlayView = root
        refreshDisplay()

        try {
            wm.addView(root, params)
        } catch (_: Exception) {
            overlayView = null
            stopSelf()
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildFloatingCalculatorView(
        params: WindowManager.LayoutParams,
        wm: WindowManager
    ): View {
        val surfaceColor = (if (isDarkMode) DarkSurface else LightSurface).toArgb()
        val surfaceLow = (if (isDarkMode) DarkSurfaceContainerLow else LightSurfaceContainerLow).toArgb()
        val primary = (if (isDarkMode) DarkPrimary else LightPrimary).toArgb()
        val onPrimary = (if (isDarkMode) DarkOnPrimary else LightOnPrimary).toArgb()
        val primaryContainer = (if (isDarkMode) DarkPrimaryContainer else LightPrimaryContainer).toArgb()
        val onPrimaryContainer = (if (isDarkMode) DarkOnPrimaryContainer else LightOnPrimaryContainer).toArgb()
        val onSurface = (if (isDarkMode) DarkOnSurface else LightOnSurface).toArgb()
        val onSurfaceVariant = (if (isDarkMode) DarkOnSurfaceVariant else LightOnSurfaceVariant).toArgb()
        val outlineVariant = (if (isDarkMode) DarkOutlineVariant else LightOutlineVariant).toArgb()
        val rippleColor = adjustAlpha(primary, 0.20f)
        val headerBg = adjustAlpha(primaryContainer, if (isDarkMode) 0.90f else 0.72f)
        val borderColor = adjustAlpha(primary, 0.55f)

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            elevation = dp(14).toFloat()
            alpha = opacityLevels[opacityStep]
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(22).toFloat()
                setColor(surfaceColor)
                setStroke(dp(1.5f), borderColor)
            }
            clipToOutline = true
        }

        // Draggable Header Bar
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(2), dp(4), dp(2))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadii = floatArrayOf(
                    dp(22).toFloat(), dp(22).toFloat(),
                    dp(22).toFloat(), dp(22).toFloat(),
                    0f, 0f, 0f, 0f
                )
                setColor(headerBg)
            }
        }

        val dragPill = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(4).toFloat()
                setColor(adjustAlpha(primary, 0.75f))
            }
        }
        header.addView(dragPill, LinearLayout.LayoutParams(dp(18), dp(4)).apply {
            marginEnd = dp(8)
        })

        val titleText = TextView(this).apply {
            text = getString(R.string.mini_calc_title)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(onPrimaryContainer)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        header.addView(titleText, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        // Opacity toggle button (cycles 100% -> 80% -> 60%)
        val opacityBtn = makeHeaderButton("◐", onPrimaryContainer, rippleColor, getString(R.string.cd_floating_opacity)) {
            opacityStep = (opacityStep + 1) % opacityLevels.size
            card.alpha = opacityLevels[opacityStep]
        }
        header.addView(opacityBtn, LinearLayout.LayoutParams(dp(38), dp(40)))

        // Maximize button -> opens full Calculator app with synced state
        val maximizeBtn = makeHeaderButton("⛶", primary, rippleColor, getString(R.string.cd_maximize_calculator)) {
            maximizeToMainApp()
        }
        header.addView(maximizeBtn, LinearLayout.LayoutParams(dp(38), dp(40)))

        // Close button -> stops overlay service cleanly
        val closeBtn = makeHeaderButton("✕", onSurfaceVariant, rippleColor, getString(R.string.cd_close_mini_calculator)) {
            stopSelf()
        }
        header.addView(closeBtn, LinearLayout.LayoutParams(dp(38), dp(40)))

        // Attach smooth drag listener to the header bar
        header.setOnTouchListener(object : View.OnTouchListener {
            private var startX = 0
            private var startY = 0
            private var touchX = 0f
            private var touchY = 0f
            private var dragging = false

            override fun onTouch(v: View, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = params.x
                        startY = params.y
                        touchX = event.rawX
                        touchY = event.rawY
                        dragging = false
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - touchX).roundToInt()
                        val dy = (event.rawY - touchY).roundToInt()
                        if (abs(dx) > 4 || abs(dy) > 4) dragging = true
                        if (dragging) {
                            val metrics = resources.displayMetrics
                            val maxX = (metrics.widthPixels - card.width).coerceAtLeast(0)
                            val maxY = (metrics.heightPixels - card.height).coerceAtLeast(0)
                            params.x = (startX + dx).coerceIn(0, maxX)
                            params.y = (startY + dy).coerceIn(dp(24), maxY.coerceAtLeast(dp(24)))
                            try {
                                wm.updateViewLayout(card, params)
                            } catch (_: IllegalArgumentException) {
                                // Overlay detached
                            }
                        }
                        return true
                    }
                    MotionEvent.ACTION_UP -> return dragging
                }
                return false
            }
        })

        card.addView(header, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        // Display area
        val displayBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.END
            setPadding(dp(14), dp(8), dp(14), dp(8))
        }

        val exprView = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(onSurfaceVariant)
            gravity = Gravity.END
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.START
        }
        expressionTextView = exprView
        displayBox.addView(exprView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val scrollView = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            isFillViewport = true
        }
        val mainView = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(onSurface)
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            maxLines = 1
        }
        displayTextView = mainView
        displayScrollView = scrollView
        scrollView.addView(mainView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        displayBox.addView(scrollView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(2)
        })

        card.addView(displayBox, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        // Subtle divider
        val divider = View(this).apply { setBackgroundColor(outlineVariant) }
        card.addView(divider, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)))

        // Working 4x5 Compact Keypad
        val keypad = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(10))
        }

        val rows = listOf(
            listOf(
                KeySpec("AC", primary, surfaceLow) { onClear() },
                KeySpec("⌫", primary, surfaceLow) { onBackspace() },
                KeySpec("%", primary, surfaceLow) { onOperator("%") },
                KeySpec("÷", primary, surfaceLow) { onOperator("÷") }
            ),
            listOf(
                KeySpec("7", onSurface, Color.TRANSPARENT) { onDigit("7") },
                KeySpec("8", onSurface, Color.TRANSPARENT) { onDigit("8") },
                KeySpec("9", onSurface, Color.TRANSPARENT) { onDigit("9") },
                KeySpec("×", primary, surfaceLow) { onOperator("×") }
            ),
            listOf(
                KeySpec("4", onSurface, Color.TRANSPARENT) { onDigit("4") },
                KeySpec("5", onSurface, Color.TRANSPARENT) { onDigit("5") },
                KeySpec("6", onSurface, Color.TRANSPARENT) { onDigit("6") },
                KeySpec("−", primary, surfaceLow) { onOperator("−") }
            ),
            listOf(
                KeySpec("1", onSurface, Color.TRANSPARENT) { onDigit("1") },
                KeySpec("2", onSurface, Color.TRANSPARENT) { onDigit("2") },
                KeySpec("3", onSurface, Color.TRANSPARENT) { onDigit("3") },
                KeySpec("+", primary, surfaceLow) { onOperator("+") }
            ),
            listOf(
                KeySpec("⛶", primary, Color.TRANSPARENT) { maximizeToMainApp() },
                KeySpec("0", onSurface, Color.TRANSPARENT) { onDigit("0") },
                KeySpec(".", onSurface, Color.TRANSPARENT) { onDigit(".") },
                KeySpec("=", onPrimary, primary, isBold = true) { onEquals() }
            )
        )

        rows.forEachIndexed { rowIdx, rowKeys ->
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            rowKeys.forEachIndexed { colIdx, spec ->
                val btn = TextView(this).apply {
                    text = spec.label
                    gravity = Gravity.CENTER
                    setTextColor(spec.textColor)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, if (spec.label == "AC") 14.5f else 18f)
                    typeface = Typeface.create(
                        Typeface.DEFAULT,
                        if (spec.isBold || spec.label == "AC") Typeface.BOLD else Typeface.NORMAL
                    )
                    isClickable = true
                    isFocusable = false
                    background = createRoundedRipple(
                        fillColor = spec.bgColor,
                        rippleColor = if (spec.bgColor == primary) adjustAlpha(onPrimary, 0.25f) else rippleColor,
                        radiusPx = dp(22).toFloat()
                    )
                    contentDescription = spec.label
                    setOnClickListener { spec.action() }
                }
                val btnParams = LinearLayout.LayoutParams(0, dp(44), 1f).apply {
                    marginStart = if (colIdx == 0) 0 else dp(4)
                }
                rowLayout.addView(btn, btnParams)
            }
            val rowParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = if (rowIdx == 0) 0 else dp(5)
            }
            keypad.addView(rowLayout, rowParams)
        }

        card.addView(keypad, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        return card
    }

    private fun makeHeaderButton(
        symbol: String,
        tint: Int,
        rippleColor: Int,
        contentDesc: String,
        onClick: () -> Unit
    ): TextView {
        return TextView(this).apply {
            text = symbol
            gravity = Gravity.CENTER
            setTextColor(tint)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isClickable = true
            isFocusable = false
            contentDescription = contentDesc
            background = createRoundedRipple(Color.TRANSPARENT, rippleColor, dp(20).toFloat())
            setOnClickListener { onClick() }
        }
    }

    private fun onDigit(digit: String) {
        if (justEvaluated || mainDisplay == "Error") {
            expression = ""
            mainDisplay = if (digit == ".") "0." else digit
            justEvaluated = false
        } else {
            mainDisplay = when {
                digit == "." -> {
                    val lastToken = mainDisplay.takeLastWhile { it.isDigit() || it == '.' }
                    if (lastToken.contains('.')) mainDisplay
                    else if (lastToken.isEmpty()) "${mainDisplay}0."
                    else "$mainDisplay."
                }
                mainDisplay == "0" -> digit
                else -> "$mainDisplay$digit"
            }
        }
        refreshDisplay()
    }

    private fun onOperator(op: String) {
        val current = if (mainDisplay == "Error") "0" else mainDisplay
        val base = if (justEvaluated) current.replace(",", "") else current

        if (op == "%") {
            val next = if (base.isEmpty() || base.last() in operators || base.last() == '(') base else "$base%"
            expression = if (justEvaluated) "" else expression
            mainDisplay = next
            justEvaluated = false
            refreshDisplay()
            return
        }

        val opChar = op.first()
        mainDisplay = when {
            base == "0" && opChar == '−' -> "−"
            base.isNotEmpty() && base.last() in operators -> base.dropLast(1) + opChar
            else -> base + opChar
        }
        expression = if (justEvaluated) "" else expression
        justEvaluated = false
        refreshDisplay()
    }

    private fun onClear() {
        expression = ""
        mainDisplay = "0"
        justEvaluated = false
        refreshDisplay()
    }

    private fun onBackspace() {
        if (justEvaluated || mainDisplay == "Error") {
            onClear()
            return
        }
        mainDisplay = if (mainDisplay.length <= 1) "0" else mainDisplay.dropLast(1).ifEmpty { "0" }
        refreshDisplay()
    }

    private fun onEquals() {
        if (mainDisplay == "Error" || mainDisplay.isBlank()) return
        when (val result = ExpressionEvaluator.evaluate(mainDisplay, isDegreeMode)) {
            is ExpressionEvaluator.EvalResult.Success -> {
                expression = "${ExpressionEvaluator.formatInputString(mainDisplay)} ="
                mainDisplay = result.formatted
                justEvaluated = true
            }
            is ExpressionEvaluator.EvalResult.Error -> {
                expression = ExpressionEvaluator.formatInputString(mainDisplay)
                mainDisplay = "Error"
                justEvaluated = true
            }
        }
        refreshDisplay()
    }

    private fun computePreview(): String {
        if (justEvaluated || mainDisplay.isBlank() || mainDisplay == "0" || mainDisplay == "Error") return ""
        val hasOp = mainDisplay.any { it in operators || it == '%' }
        if (!hasOp) return ""
        return when (val res = ExpressionEvaluator.evaluate(mainDisplay, isDegreeMode)) {
            is ExpressionEvaluator.EvalResult.Success -> res.formatted
            is ExpressionEvaluator.EvalResult.Error -> ""
        }
    }

    private fun refreshDisplay() {
        val displayStr = if (justEvaluated) {
            mainDisplay
        } else {
            ExpressionEvaluator.formatInputString(mainDisplay)
        }
        val preview = computePreview()
        val topText = when {
            expression.isNotEmpty() -> expression
            preview.isNotEmpty() -> "= $preview"
            else -> ""
        }

        expressionTextView?.text = topText
        displayTextView?.apply {
            text = displayStr
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (displayStr.length > 10) 21f else 28f)
        }
        displayScrollView?.post {
            displayScrollView?.fullScroll(HorizontalScrollView.FOCUS_RIGHT)
        }
    }

    private fun maximizeToMainApp() {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_SYNC_BACK, true)
            putExtra(EXTRA_EXPRESSION, expression)
            putExtra(EXTRA_DISPLAY, mainDisplay)
            putExtra(EXTRA_JUST_EVALUATED, justEvaluated)
        }
        startActivity(openIntent)
        stopSelf()
    }

    private fun removeOverlaySafely() {
        val view = overlayView ?: return
        try {
            windowManager?.removeView(view)
        } catch (_: IllegalArgumentException) {
            // Already removed
        } finally {
            overlayView = null
        }
    }

    private fun createRoundedRipple(fillColor: Int, rippleColor: Int, radiusPx: Float): Drawable {
        val normal = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setColor(fillColor)
        }
        val pressedOverlay = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setColor(rippleColor)
        }
        val pressedBase = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setColor(fillColor)
        }
        val pressed = LayerDrawable(arrayOf(pressedBase, pressedOverlay))
        return StateListDrawable().apply {
            setEnterFadeDuration(40)
            setExitFadeDuration(120)
            addState(intArrayOf(android.R.attr.state_pressed), pressed)
            addState(intArrayOf(), normal)
        }
    }

    private fun adjustAlpha(color: Int, factor: Float): Int {
        val alpha = (Color.alpha(color) * factor).roundToInt().coerceIn(0, 255)
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).roundToInt()

    private fun dp(value: Float): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value,
            resources.displayMetrics
        ).roundToInt()

    private data class KeySpec(
        val label: String,
        val textColor: Int,
        val bgColor: Int,
        val isBold: Boolean = false,
        val action: () -> Unit
    )

    companion object {
        private const val CHANNEL_ID = "floating_calculator_channel"
        private const val NOTIFICATION_ID = 4102

        const val ACTION_STOP = "com.cluay.calculator.india.action.STOP_FLOATING"
        const val EXTRA_EXPRESSION = "extra_expression"
        const val EXTRA_DISPLAY = "extra_display"
        const val EXTRA_JUST_EVALUATED = "extra_just_evaluated"
        const val EXTRA_IS_DARK = "extra_is_dark"
        const val EXTRA_IS_DEGREE = "extra_is_degree"
        const val EXTRA_SYNC_BACK = "extra_sync_back"

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingCalculatorService::class.java))
        }
    }
}
