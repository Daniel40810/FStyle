package com.dan.fdaterangepicker;

import java.time.LocalDate;
import java.util.EventListener;

/** Wird benachrichtigt, sobald Start- und Enddatum feststehen. */
public interface FDateRangepickerListener extends EventListener {
    void rangeSelected(LocalDate start, LocalDate end);
}
