package com.safar.browser.ui.components

import android.content.Context
import android.os.Build
import android.util.AttributeSet
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.webkit.WebView

/**
 * A custom [WebView] that enforces incognito/private keyboard mode when [isPrivateMode] is true.
 *
 * On Android O+ it sets [EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING] on every
 * [InputConnection] the WebView creates — this covers ALL text fields inside web pages
 * (search boxes, login forms, comment fields, etc.) so the keyboard never learns from,
 * saves, or suggests based on text entered in a private tab.
 *
 * Additionally it sets [EditorInfo.TYPE_TEXT_FLAG_NO_SUGGESTIONS] and disables
 * auto-correct at the InputConnection level so that even keyboards that don't honour
 * the IME flag still behave correctly in private mode.
 */
class SafarWebView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.webViewStyle
) : WebView(context, attrs, defStyleAttr) {

    /** Set to `true` to activate private/incognito keyboard behaviour. */
    var isPrivateMode: Boolean = false

    override fun onCreateInputConnection(outAttrs: EditorInfo): InputConnection? {
        val ic = super.onCreateInputConnection(outAttrs) ?: return null

        if (isPrivateMode) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                // Primary flag: tells well-behaved IMEs (Gboard, SwiftKey, etc.)
                // not to personalise or learn from this session.
                outAttrs.imeOptions = outAttrs.imeOptions or
                        EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
            }

            // Belt-and-suspenders: also disable suggestions at the input type level.
            outAttrs.inputType = outAttrs.inputType or
                    android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS

            // Disable auto-correct at the InputType level.
            outAttrs.inputType = outAttrs.inputType and
                    android.text.InputType.TYPE_TEXT_FLAG_AUTO_CORRECT.inv()

            // Request that the IME not show completions.
            outAttrs.inputType = outAttrs.inputType and
                    android.text.InputType.TYPE_TEXT_FLAG_AUTO_COMPLETE.inv()

            // Private IME options understood by Gboard and SwiftKey:
            // "nm"               → no microphone key
            // "noLearning=true"  → Gboard-specific no-learning flag
            outAttrs.privateImeOptions =
                buildString {
                    val existing = outAttrs.privateImeOptions
                    if (!existing.isNullOrBlank()) {
                        append(existing)
                        append(",")
                    }
                    append("nm,noLearning=true,com.google.android.inputmethod.latin.noMicrophoneKey=true")
                }
        }

        return ic
    }
}
