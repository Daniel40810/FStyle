package com.dan.fmodelcombo;

/**
 * FPickMode &mdash; legt fest, welche OBJ-Direktive die "Teile" eines Modells fuer
 * {@link FModelPartComboBox} definiert: benannte Blender-Objekte/Gruppen ({@code o}/{@code g})
 * oder Materialslots ({@code usemtl}).
 *
 * @author com.dan
 */
public enum FPickMode {
    /** Ein Teil pro {@code o}-Zeile (Blender-Objektname), ersatzweise pro {@code g}-Zeile. */
    OBJECT_GROUP,
    /** Ein Teil pro Materialslot ({@code usemtl}-Zeile). */
    MATERIAL
}
