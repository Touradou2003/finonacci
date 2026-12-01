package parallel;

import schedule.staticSchedule;
import schedule.selfSchedule;
import schedule.guidedSelfSchedule;
import sequentiel.Fibonacci;

/**
 * Calcul parallèle de Fibonacci avec 4 threads.
 *
 * On parallélise cette boucle séquentielle :
 *     for (int i = 0; i < size; i++) fib.fibonacci(tableau[i]);
 *
 * Trois stratégies sont comparées :
 *   1. Static Scheduling   : chaque thread reçoit un bloc fixe d'indices avant de démarrer
 *   2. Self Scheduling     : chaque thread demande un bloc de K indices quand il est libre
 *   3. Guided Scheduling   : comme Self, mais les blocs diminuent progressivement de taille
 */
public class CalculFibonacciParallel {

    // ----------------------------------------------------------------
    // Données partagées entre toutes les stratégies
    // ----------------------------------------------------------------

    // Tableau des valeurs dont on calcule le Fibonacci (fib(38), fib(39), ...)
    static final int[] tableau = {38, 39, 40, 41, 38, 39, 40, 41,
                                  38, 39, 40, 41, 38, 39, 40, 41};

    static final int size       = tableau.length; // 16 éléments
    static final int numThreads = 4;              // nombre de threads imposé par le TP

    // Objet Fibonacci partagé entre tous les threads.
    // Sûr car fibonacci() n'utilise que des variables locales (pas d'état partagé).
    static final Fibonacci fib = new Fibonacci();


    // ================================================================
    // STRATÉGIE 1 — STATIC SCHEDULING
    // ================================================================
    // Principe : avant de lancer les threads, on découpe [0, size-1]
    // en numThreads blocs de taille fixe. Chaque thread reçoit son
    // bloc une seule fois et ne se synchronise plus ensuite.
    // ================================================================

    static staticSchedule schedulerStatic; // scheduler partagé entre les threads

    static long staticScheduling() throws InterruptedException {

        // Découpe les indices en 4 blocs égaux : [0,3] [4,7] [8,11] [12,15]
        schedulerStatic = new staticSchedule(0, size - 1, numThreads);

        // Création des tâches et des threads
        TacheStatic[] taches  = new TacheStatic[numThreads];
        Thread[]      threads = new Thread[numThreads];
        for (int i = 0; i < numThreads; i++) taches[i]  = new TacheStatic();
        for (int i = 0; i < numThreads; i++) threads[i] = new Thread(taches[i]);

        // FORK : lancement de tous les threads en parallèle
        long debut = System.currentTimeMillis();
        for (Thread t : threads) t.start();

        // JOIN : le thread principal attend que tous aient terminé
        for (Thread t : threads) t.join();

        return System.currentTimeMillis() - debut;
    }

    // Code exécuté par chaque thread en Static Scheduling
    static class TacheStatic implements Runnable {
        @Override
        public void run() {
            staticSchedule.LoopRange bloc;
            // Le thread demande son bloc au scheduler (synchronized : un seul à la fois)
            // En static scheduling, chaque thread ne reçoit qu'un seul bloc
            while ((bloc = schedulerStatic.loopGetRange()) != null) {
                for (int j = bloc.start; j <= bloc.end; j++) {
                    fib.fibonacci(tableau[j]); // calcul de Fibonacci pour l'élément j
                }
            }
        }
    }


    // ================================================================
    // STRATÉGIE 2 — SELF SCHEDULING (taille de bloc = K)
    // ================================================================
    // Principe : aucun bloc n'est pré-assigné. Dès qu'un thread est
    // libre, il demande K indices au scheduler. Les threads rapides
    // prennent automatiquement plus de travail → meilleur équilibre.
    //
    // K petit → bonne répartition mais beaucoup de synchronisations
    // K grand → peu de synchronisations mais risque de déséquilibre
    // ================================================================

    static selfSchedule schedulerSelf; // champs statiques dans selfSchedule

    static long selfScheduling(int K) throws InterruptedException {

        // new selfSchedule(...) réinitialise les champs statiques pour ce test
        schedulerSelf = new selfSchedule(0, size - 1, K);

        TacheSelf[] taches  = new TacheSelf[numThreads];
        Thread[]    threads = new Thread[numThreads];
        for (int i = 0; i < numThreads; i++) taches[i]  = new TacheSelf();
        for (int i = 0; i < numThreads; i++) threads[i] = new Thread(taches[i]);

        // FORK
        long debut = System.currentTimeMillis();
        for (Thread t : threads) t.start();

        // JOIN
        for (Thread t : threads) t.join();

        return System.currentTimeMillis() - debut;
    }

    // Code exécuté par chaque thread en Self Scheduling
    static class TacheSelf implements Runnable {
        @Override
        public void run() {
            selfSchedule.LoopRange bloc;
            // Le thread redemande un bloc de K indices dès qu'il a terminé le précédent
            // loopGetRange() retourne null quand il n'y a plus d'indices disponibles
            while ((bloc = selfSchedule.loopGetRange()) != null) {
                for (int j = bloc.start; j <= bloc.end; j++) {
                    fib.fibonacci(tableau[j]);
                }
            }
        }
    }


    // ================================================================
    // STRATÉGIE 3 — GUIDED SELF SCHEDULING
    // ================================================================
    // Principe : variante du Self Scheduling où la taille des blocs
    // décroît au fil du temps selon la formule :
    //     taille = max(indices_restants / numThreads, minSize)
    //
    // → Grands blocs au début  : peu de synchronisations
    // → Petits blocs à la fin  : meilleur équilibre de charge
    // ================================================================

    static guidedSelfSchedule schedulerGuided;

    static long guidedSelfScheduling() throws InterruptedException {

        // minSize=1 : la taille minimale d'un bloc est 1 élément
        schedulerGuided = new guidedSelfSchedule(0, size - 1, numThreads, 1);

        TacheGuided[] taches  = new TacheGuided[numThreads];
        Thread[]      threads = new Thread[numThreads];
        for (int i = 0; i < numThreads; i++) taches[i]  = new TacheGuided();
        for (int i = 0; i < numThreads; i++) threads[i] = new Thread(taches[i]);

        // FORK
        long debut = System.currentTimeMillis();
        for (Thread t : threads) t.start();

        // JOIN
        for (Thread t : threads) t.join();

        return System.currentTimeMillis() - debut;
    }

    // Code exécuté par chaque thread en Guided Self Scheduling
    static class TacheGuided implements Runnable {
        @Override
        public void run() {
            guidedSelfSchedule.LoopRange bloc;
            // Les premiers blocs sont grands, les suivants de plus en plus petits
            while ((bloc = schedulerGuided.loopGetRange()) != null) {
                for (int j = bloc.start; j <= bloc.end; j++) {
                    fib.fibonacci(tableau[j]);
                }
            }
        }
    }


    // ================================================================
    // MAIN : exécution de toutes les stratégies + tableau comparatif
    // ================================================================
    public static void main(String[] args) throws InterruptedException {

        System.out.println("=== Calcul de Fibonacci parallèle (" + numThreads + " threads) ===\n");

        // Version séquentielle — sert de référence pour calculer l'accélération
        long debut = System.currentTimeMillis();
        for (int i = 0; i < size; i++) fib.fibonacci(tableau[i]);
        long tSeq = System.currentTimeMillis() - debut;

        // Exécution de chaque stratégie et mesure du temps
        long tStatic  = staticScheduling();
        long tSelfK1  = selfScheduling(1);
        long tSelfK2  = selfScheduling(2);
        long tSelfK4  = selfScheduling(4);
        long tSelfK8  = selfScheduling(8);
        long tGuided  = guidedSelfScheduling();

        // Tableau comparatif
        // Accélération = Temps séquentiel / Temps parallèle  (idéal théorique = 4,00)
        System.out.println("+--------------------------------+----------+-------------+");
        System.out.println("|           Stratégie            |Temps (ms)|Accélération |");
        System.out.println("+--------------------------------+----------+-------------+");
        afficherLigne("Séquentiel",              tSeq,    tSeq);
        afficherLigne("Static Scheduling",       tStatic, tSeq);
        afficherLigne("Self Scheduling  K=1",    tSelfK1, tSeq);
        afficherLigne("Self Scheduling  K=2",    tSelfK2, tSeq);
        afficherLigne("Self Scheduling  K=4",    tSelfK4, tSeq);
        afficherLigne("Self Scheduling  K=8",    tSelfK8, tSeq);
        afficherLigne("Guided Self Scheduling",  tGuided, tSeq);
        System.out.println("+--------------------------------+----------+-------------+");
    }

    // Affiche une ligne du tableau : nom, temps mesuré, et accélération
    static void afficherLigne(String nom, long temps, long tSeq) {
        double acceleration = (temps > 0) ? (double) tSeq / temps : 0.0;
        System.out.printf("| %-30s | %8d | x%-11.2f |%n", nom, temps, acceleration);
    }
}
