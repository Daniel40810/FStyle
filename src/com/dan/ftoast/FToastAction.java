package com.dan.ftoast;

/** Callback für den optionalen Action-Link eines {@link FToast} (z. B. "Rückgängig"). */
@FunctionalInterface
public interface FToastAction {

    void onAction(FToast toast);
}
