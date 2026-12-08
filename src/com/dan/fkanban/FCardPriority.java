package com.dan.fkanban;

import java.awt.Color;

/** Feste, semantische Priorität einer Kanban-Karte (Akzentstreifen links). */
public enum FCardPriority {
    NONE(null),
    LOW(new Color(0x00, 0xCC, 0x66)),
    MEDIUM(new Color(0xFF, 0x8C, 0x00)),
    HIGH(new Color(0xB3, 0x00, 0x1B));

    public final Color color;

    FCardPriority(Color color) {
        this.color = color;
    }
}
