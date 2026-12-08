package com.dan.fdal.spatial;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Analog zu {@code com.dan.fdal.color.ConnectionProvider}. Bewusst als
 * eigenes Interface im spatial-Paket gehalten (ein Paket pro DAL-Familie,
 * siehe f-style-swing-Skill), nicht aus dem color-Paket importiert.
 * <p>
 * Falls du stattdessen eine gemeinsame Connection-Quelle (z.B.
 * FConnectionPool/FDatabaseManager) verwenden willst, kann ein Adapter
 * {@code () -> pool.borrow()} hier eingesetzt werden.
 */
@FunctionalInterface
public interface ConnectionProvider {
    Connection getConnection() throws SQLException;
}
