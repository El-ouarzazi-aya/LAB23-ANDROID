package com.example.jnidemo;

import android.util.Log;

/**
 * Classe dédiée à la gestion de la sécurité native.
 * Sépare proprement la logique défensive du reste de l'application.
 */
public class NativeSecurityManager {

    private static final String TAG = "SEC_MANAGER";

    // Codes de statut retournés par getSecurityStatus()
    public static final int STATUS_OK              = 0;
    public static final int STATUS_TRACE_DETECTED  = 1;
    public static final int STATUS_MAPS_SUSPICIOUS = 2;
    public static final int STATUS_BOTH_SIGNALS    = 3;

    static {
        System.loadLibrary("security-lib");
    }

    // --- Méthodes natives déclarées (Variante A) ---
    public native boolean isTracedNative();
    public native boolean isMapsContaminated();
    public native int     getSecurityStatus();

    // --- Méthode Java qui produit un message lisible (Variante C) ---
    public String getStatusLabel() {
        int code = getSecurityStatus();
        switch (code) {
            case STATUS_OK:
                return "Environnement sain (code 0)";
            case STATUS_TRACE_DETECTED:
                return "Débogueur détecté — trace active (code 1)";
            case STATUS_MAPS_SUSPICIOUS:
                return "Bibliothèque suspecte en mémoire (code 2)";
            case STATUS_BOTH_SIGNALS:
                return "Double signal — trace + bibliothèque suspecte (code 3)";
            default:
                return "Statut inconnu (code " + code + ")";
        }
    }

    // --- Indique si l'environnement est sûr ---
    public boolean isEnvironmentSafe() {
        int code = getSecurityStatus();
        Log.i(TAG, "isEnvironmentSafe() → code=" + code);
        return code == STATUS_OK;
    }

    // --- Retourne le code couleur associé au statut ---
    public int getStatusColor() {
        int code = getSecurityStatus();
        switch (code) {
            case STATUS_OK:              return 0xFF2E7D32; // vert foncé
            case STATUS_TRACE_DETECTED:  return 0xFFE53935; // rouge
            case STATUS_MAPS_SUSPICIOUS: return 0xFFFF6F00; // orange
            case STATUS_BOTH_SIGNALS:    return 0xFF880E4F; // bordeaux
            default:                     return 0xFF616161; // gris
        }
    }
}