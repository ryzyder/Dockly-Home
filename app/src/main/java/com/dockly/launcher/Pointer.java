package com.dockly.launcher;

import android.view.MotionEvent;
import android.view.View;

/** Soporte de mouse / air mouse: al pasar el puntero la vista toma el foco (reutiliza el resalte del mando). */
final class Pointer {
    /** Quita el resalte de foco por defecto (solo existe desde Android 8; en 7.1 no hace falta). */
    static void noHighlight(android.view.View v) {
        if (android.os.Build.VERSION.SDK_INT >= 26) v.setDefaultFocusHighlightEnabled(false);
    }

    private Pointer() {}

    /** Llamar en toda vista enfocable y pulsable. En modo táctil (mouse) sin esto la vista nunca recibe foco. */
    static void hover(View v) {
        v.setFocusableInTouchMode(true);
        v.setOnHoverListener((x, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_HOVER_ENTER && !x.hasFocus()) x.requestFocus();
            return false;
        });
    }
}
