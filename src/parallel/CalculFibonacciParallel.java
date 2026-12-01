package parallel;

import schedule.staticSchedule;
import schedule.selfSchedule;
import schedule.guidedSelfSchedule;
import sequentiel.Fibonacci;

public class CalculFibonacciParallel {

    static final int[] tableau = {38, 39, 40, 41, 38, 39, 40, 41,
                                  38, 39, 40, 41, 38, 39, 40, 41};
    static final int size       = tableau.length; // 16 elements
    static final int numThreads = 4;
    static final Fibonacci fib  = new Fibonacci(); // thread-safe : aucun etat mutable

    // Lance numThreads threads executant la meme tache, retourne le temps en ms
    static long run(Runnable tache) throws InterruptedException {
        Thread[] threads = new Thread[numThreads];
        for (int i = 0; i < numThreads; i++) threads[i] = new Thread(tache);
        long debut = System.currentTimeMillis();
        for (Thread t : threads) t.start();  // FORK
        for (Thread t : threads) t.join();   // JOIN
        return System.currentTimeMillis() - debut;
    }

    public static void main(String[] args) throws InterruptedException {

        // --- Sequentiel (reference) ---
        long debut = System.currentTimeMillis();
        for (int i = 0; i < size; i++) fib.fibonacci(tableau[i]);
        long tSeq = System.currentTimeMillis() - debut;

        // --- Static Scheduling ---
        // Chaque thread recoit un bloc fixe de size/numThreads indices avant de demarrer
        staticSchedule sStatic = new staticSchedule(0, size - 1, numThreads);
        long tStatic = run(() -> {
            staticSchedule.LoopRange r;
            while ((r = sStatic.loopGetRange()) != null)
                for (int j = r.start; j <= r.end; j++) fib.fibonacci(tableau[j]);
        });

        // --- Self Scheduling K = 1, 2, 4, 8 ---
        // Chaque thread demande un bloc de K indices a la demande (dynamique)
        int[]  kValues   = {1, 2, 4, 8};
        long[] tSelf     = new long[kValues.length];
        for (int k = 0; k < kValues.length; k++) {
            new selfSchedule(0, size - 1, kValues[k]); // reinitialise les champs statiques
            tSelf[k] = run(() -> {
                selfSchedule.LoopRange r;
                while ((r = selfSchedule.loopGetRange()) != null)
                    for (int j = r.start; j <= r.end; j++) fib.fibonacci(tableau[j]);
            });
        }

        // --- Guided Self Scheduling ---
        // Blocs de taille decroissante : grands au debut (peu de synchro),
        // petits a la fin (meilleur equilibre de charge)
        guidedSelfSchedule sGuided = new guidedSelfSchedule(0, size - 1, numThreads, 1);
        long tGuided = run(() -> {
            guidedSelfSchedule.LoopRange r;
            while ((r = sGuided.loopGetRange()) != null)
                for (int j = r.start; j <= r.end; j++) fib.fibonacci(tableau[j]);
        });

        // --- Tableau comparatif ---
        System.out.println("+--------------------------------+----------+-------------+");
        System.out.println("|           Strategie            |Temps (ms)|Acceleration |");
        System.out.println("+--------------------------------+----------+-------------+");
        printRow("Sequentiel",            tSeq,    tSeq);
        printRow("Static Scheduling",     tStatic, tSeq);
        for (int k = 0; k < kValues.length; k++)
            printRow("Self Scheduling  K=" + kValues[k], tSelf[k], tSeq);
        printRow("Guided Self Scheduling", tGuided, tSeq);
        System.out.println("+--------------------------------+----------+-------------+");
    }

    static void printRow(String nom, long temps, long tSeq) {
        System.out.printf("| %-30s | %8d | x%-11.2f |%n",
                nom, temps, (temps > 0) ? (double) tSeq / temps : 0.0);
    }
}
