package com.printlab.ui.controller;

/**
 * Stato dell'indicatore visivo di una bobina di filamento (RF-12, RF-13, RB-4).
 * <ul>
 *   <li>{@code ROSSO}: peso_residuo &lt; soglia_allarme</li>
 *   <li>{@code GIALLO}: peso_residuo &lt; 30% * peso_originale</li>
 *   <li>{@code VERDE}: altrimenti</li>
 * </ul>
 */
public enum StatoIndicatore {
    ROSSO,
    GIALLO,
    VERDE
}
