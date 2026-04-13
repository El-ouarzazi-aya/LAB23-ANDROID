package com.example.jnidemo;

import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.widget.TextView;

public class MainActivity extends AppCompatActivity {

    public native String helloFromJNI();
    public native int    factorial(int n);
    public native String reverseString(String s);
    public native int    sumArray(int[] values);
    public native int[]  matMul(int[] A, int[] B, int N);
    public native boolean hasInvalidChars(String s);
    public native long   nativeBenchmark(int iterations);

    static { System.loadLibrary("native-lib"); }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        TextView tvHello   = findViewById(R.id.tvHello);
        TextView tvFact    = findViewById(R.id.tvFact);
        TextView tvReverse = findViewById(R.id.tvReverse);
        TextView tvArray   = findViewById(R.id.tvArray);
        TextView tvMatrix  = findViewById(R.id.tvMatrix);
        TextView tvCheck   = findViewById(R.id.tvCheck);
        TextView tvBench   = findViewById(R.id.tvBench);

        tvHello.setText(helloFromJNI());

        int f = factorial(7);
        tvFact.setText(f >= 0 ? "7! = " + f : "Erreur : code " + f);

        tvReverse.setText("Inversé : " + reverseString("Android JNI"));

        int[] data = {5, 15, 25, 35, 45};
        int s = sumArray(data);
        tvArray.setText("Somme {5,15,25,35,45} = " + s);

        int N = 2;
        int[] A = {1, 2, 3, 4};
        int[] B = {5, 6, 7, 8};
        int[] C = matMul(A, B, N);
        tvMatrix.setText(
                "Mat 2×2 A×B =\n" +
                        "[" + C[0] + ", " + C[1] + "]\n" +
                        "[" + C[2] + ", " + C[3] + "]"
        );

        String testStr = "hello<world";
        tvCheck.setText("\"" + testStr + "\" contient chars interdits : " + hasInvalidChars(testStr));

        final int ITER = 1_000_000;
        long nativeNs = nativeBenchmark(ITER);
        long t1 = System.nanoTime();
        long x = 0;
        for (int i = 1; i <= ITER; i++) x += i;
        long javaNs = System.nanoTime() - t1;
        tvBench.setText("Bench " + ITER + " iters — Java: " + javaNs + " ns | C++: " + nativeNs + " ns");
    }
}