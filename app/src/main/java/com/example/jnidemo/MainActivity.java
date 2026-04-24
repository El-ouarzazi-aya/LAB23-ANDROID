package com.example.jnidemo;

import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.widget.TextView;

public class MainActivity extends AppCompatActivity {

    // Fonctions JNI existantes (native-lib)
    public native String  helloFromJNI();
    public native int     factorial(int n);
    public native String  reverseString(String s);
    public native int     sumArray(int[] values);
    public native int[]   matMul(int[] A, int[] B, int N);
    public native boolean hasInvalidChars(String s);
    public native long    nativeBenchmark(int iterations);

    static { System.loadLibrary("native-lib"); }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // --- Vues sécurité ---
        TextView tvSecStatus  = findViewById(R.id.tvSecStatus);
        TextView tvSecDetail  = findViewById(R.id.tvSecDetail);
        TextView tvTraceCheck = findViewById(R.id.tvTraceCheck);
        TextView tvMapsCheck  = findViewById(R.id.tvMapsCheck);

        // --- Vues fonctions JNI ---
        TextView tvHello   = findViewById(R.id.tvHello);
        TextView tvFact    = findViewById(R.id.tvFact);
        TextView tvReverse = findViewById(R.id.tvReverse);
        TextView tvArray   = findViewById(R.id.tvArray);
        TextView tvMatrix  = findViewById(R.id.tvMatrix);
        TextView tvCheck   = findViewById(R.id.tvCheck);
        TextView tvBench   = findViewById(R.id.tvBench);

        // --- Initialisation du gestionnaire de sécurité ---
        NativeSecurityManager secMgr = new NativeSecurityManager();

        // Récupère le statut complet (code 0/1/2/3)
        int secCode = secMgr.getSecurityStatus();
        String secLabel = secMgr.getStatusLabel();
        int secColor = secMgr.getStatusColor();

        // Affichage du statut global
        tvSecStatus.setText("Statut sécurité : " + secLabel);
        tvSecStatus.setTextColor(secColor);

        // Détail des deux contrôles individuels
        boolean traced = secMgr.isTracedNative();
        boolean maps   = secMgr.isMapsContaminated();
        tvTraceCheck.setText("Contrôle ptrace    : " + (traced ? "SUSPECT ⚠" : "OK ✓"));
        tvTraceCheck.setTextColor(traced ? 0xFFE53935 : 0xFF2E7D32);
        tvMapsCheck.setText("Contrôle /proc/maps : " + (maps   ? "SUSPECT ⚠" : "OK ✓"));
        tvMapsCheck.setTextColor(maps ? 0xFFE53935 : 0xFF2E7D32);

        // Explication du code de statut (Variante C)
        tvSecDetail.setText(buildDetailMessage(secCode));

        // --- Fonctions JNI autorisées uniquement si environnement sain ---
        if (secMgr.isEnvironmentSafe()) {

            tvHello.setText(helloFromJNI());

            int f = factorial(7);
            tvFact.setText(f >= 0 ? "7! = " + f : "Erreur factoriel : code " + f);

            tvReverse.setText("Inversé : " + reverseString("Android JNI"));

            int[] data = {5, 15, 25, 35, 45};
            tvArray.setText("Somme {5,15,25,35,45} = " + sumArray(data));

            int N = 2;
            int[] A = {1, 2, 3, 4};
            int[] B = {5, 6, 7, 8};
            int[] C = matMul(A, B, N);
            tvMatrix.setText(
                    "Matrice A×B =\n" +
                            "[" + C[0] + ", " + C[1] + "]\n" +
                            "[" + C[2] + ", " + C[3] + "]"
            );

            String testStr = "hello<world";
            tvCheck.setText("\"" + testStr + "\" — chars interdits : "
                    + hasInvalidChars(testStr));

            final int ITER = 1_000_000;
            long nativeNs = nativeBenchmark(ITER);
            long t1 = System.nanoTime();
            long x = 0;
            for (int i = 1; i <= ITER; i++) x += i;
            long javaNs = System.nanoTime() - t1;
            tvBench.setText("Bench " + ITER + " iters\nJava : " + javaNs
                    + " ns\nC++  : " + nativeNs + " ns");

        } else {
            // Environnement suspect → toutes les fonctions sensibles bloquées
            String blocked = "[ bloqué — environnement suspect ]";
            tvHello.setText(blocked);
            tvFact.setText(blocked);
            tvReverse.setText(blocked);
            tvArray.setText(blocked);
            tvMatrix.setText(blocked);
            tvCheck.setText(blocked);
            tvBench.setText(blocked);
        }
    }

    // Construit un message explicatif selon le code (Variante C)
    private String buildDetailMessage(int code) {
        switch (code) {
            case NativeSecurityManager.STATUS_OK:
                return "Aucun signal suspect détecté. Fonctions natives autorisées.";
            case NativeSecurityManager.STATUS_TRACE_DETECTED:
                return "Un débogueur semble attaché au processus (ptrace). "
                        + "Les fonctions sensibles sont bloquées.";
            case NativeSecurityManager.STATUS_MAPS_SUSPICIOUS:
                return "Une bibliothèque d'instrumentation a été trouvée en mémoire "
                        + "(Frida, Xposed, etc.). Fonctions sensibles bloquées.";
            case NativeSecurityManager.STATUS_BOTH_SIGNALS:
                return "Double détection : débogueur actif ET bibliothèque suspecte. "
                        + "Accès entièrement restreint.";
            default:
                return "Statut indéterminé.";
        }
    }
}