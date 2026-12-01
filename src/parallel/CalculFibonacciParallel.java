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
    // Variables globales partagées entre toutes les stratégies
    // ----------------------------------------------------------------

    /**
     * Les valeurs du tableau pour lesquelles on calcule Fibonacci.
     * Exemple : tableau[0] = 38 → on calcule fib(38).
     * On utilise 4 répétitions de {38,39,40,41} pour avoir 16 éléments
     * avec des charges de calcul comparables entre threads.
     */
    static final int[] tableau = {38, 39, 40, 41, 38, 39, 40, 41,
                                  38, 39, 40, 41, 38, 39, 40, 41};

    /** Nombre total d'éléments à traiter = 16. */
    static final int size = tableau.length;

    /** Nombre de threads à utiliser — imposé à 4 par l'énoncé du TP. */
    static final int numThreads = 4;

    /**
     * Objet qui contient la méthode fibonacci(n).
     * Il est partagé entre tous les threads car fibonacci() n'utilise
     * que des variables locales → aucun risque de conflit entre threads.
     */
    static final Fibonacci fib = new Fibonacci();

    /**
     * Scheduler utilisé par la stratégie Static Scheduling.
     * Il est déclaré ici (en dehors des méthodes) pour être accessible
     * depuis la classe interne TacheStatic.
     */
    static staticSchedule schedulerStatic;

    /**
     * Scheduler utilisé par la stratégie Self Scheduling.
     * Ses champs internes sont statiques : créer un new selfSchedule(...)
     * réinitialise automatiquement l'état pour le prochain test.
     */
    static selfSchedule schedulerSelf;

    /**
     * Scheduler utilisé par la stratégie Guided Self Scheduling.
     * Il est déclaré ici pour être accessible depuis TacheGuided.
     */
    static guidedSelfSchedule schedulerGuided;


    // ================================================================
    // STRATÉGIE 1 — STATIC SCHEDULING
    // ================================================================
    // Principe : avant de lancer les threads, on découpe [0, size-1]
    // en numThreads blocs de taille fixe. Chaque thread reçoit son
    // bloc une seule fois et ne se synchronise plus ensuite.
    // ================================================================

    /**
     * Lance le calcul en Static Scheduling et retourne le temps d'exécution en ms.
     *
     * Les 16 indices sont découpés en 4 blocs fixes avant le départ :
     *   Thread 1 → indices [0,  3]
     *   Thread 2 → indices [4,  7]
     *   Thread 3 → indices [8, 11]
     *   Thread 4 → indices [12,15]
     * Chaque thread calcule son bloc sans interagir avec les autres.
     */
    static long staticScheduling() throws InterruptedException {

        // Initialise le scheduler : découpe [0, size-1] en numThreads blocs égaux
        schedulerStatic = new staticSchedule(0, size - 1, numThreads);

        // Crée les tâches (le code à exécuter) et les threads (les exécuteurs)
        TacheStatic[] taches  = new TacheStatic[numThreads];
        Thread[]      threads = new Thread[numThreads];
        for (int i = 0; i < numThreads; i++) taches[i]  = new TacheStatic();
        for (int i = 0; i < numThreads; i++) threads[i] = new Thread(taches[i]);

        // FORK : démarre tous les threads en même temps — le calcul parallèle commence
        long debut = System.currentTimeMillis();
        for (Thread t : threads) t.start();

        // JOIN : le thread principal bloque ici jusqu'à ce que tous aient terminé
        for (Thread t : threads) t.join();

        return System.currentTimeMillis() - debut; // temps total mesuré en ms
    }

    /**
     * Tâche exécutée par chaque thread en Static Scheduling.
     * Chaque thread appelle loopGetRange() une seule fois pour connaître
     * son bloc d'indices, puis calcule Fibonacci sur chaque indice du bloc.
     */
    static class TacheStatic implements Runnable {
        @Override
        public void run() {
            // 'bloc' contient les indices de début et de fin attribués à ce thread
            staticSchedule.LoopRange bloc;

            // loopGetRange() est synchronized : un seul thread y entre à la fois
            // En static scheduling, chaque thread ne reçoit qu'un seul bloc (puis null)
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

    /**
     * Lance le calcul en Self Scheduling avec des blocs de taille K,
     * et retourne le temps d'exécution en ms.
     *
     * @param K taille de chaque bloc d'indices distribué à la demande.
     *          Testé pour K = 1, 2, 4 et 8 dans ce TP.
     */
    static long selfScheduling(int K) throws InterruptedException {

        // Crée un nouveau scheduler avec le groupSize K.
        // Comme les champs de selfSchedule sont statiques, cela réinitialise
        // l'état du scheduler pour ce test (efface les résultats du test précédent).
        schedulerSelf = new selfSchedule(0, size - 1, K);

        TacheSelf[] taches  = new TacheSelf[numThreads];
        Thread[]    threads = new Thread[numThreads];
        for (int i = 0; i < numThreads; i++) taches[i]  = new TacheSelf();
        for (int i = 0; i < numThreads; i++) threads[i] = new Thread(taches[i]);

        // FORK : tous les threads démarrent et demandent des blocs à la demande
        long debut = System.currentTimeMillis();
        for (Thread t : threads) t.start();

        // JOIN : attend que tous les threads aient épuisé les indices disponibles
        for (Thread t : threads) t.join();

        return System.currentTimeMillis() - debut;
    }

    /**
     * Tâche exécutée par chaque thread en Self Scheduling.
     * Le thread redemande un nouveau bloc de K indices dès qu'il a
     * terminé le précédent, jusqu'à épuisement de tous les indices.
     */
    static class TacheSelf implements Runnable {
        @Override
        public void run() {
            selfSchedule.LoopRange bloc;

            // Boucle : le thread prend un bloc, le traite, en reprend un autre, etc.
            // loopGetRange() retourne null quand tous les indices ont été distribués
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

    /**
     * Lance le calcul en Guided Self Scheduling et retourne le temps en ms.
     *
     * Les premiers blocs sont grands (réduit l'overhead de synchronisation),
     * puis diminuent progressivement pour mieux équilibrer la charge finale.
     * minSize = 1 : un bloc peut descendre jusqu'à 1 seul élément.
     */
    static long guidedSelfScheduling() throws InterruptedException {

        // 4e argument = minSize : taille minimale d'un bloc (ici 1 élément)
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

    /**
     * Tâche exécutée par chaque thread en Guided Self Scheduling.
     * Fonctionne comme TacheSelf, mais les blocs reçus sont de plus
     * en plus petits au fur et à mesure que l'exécution avance.
     */
    static class TacheGuided implements Runnable {
        @Override
        public void run() {
            guidedSelfSchedule.LoopRange bloc;

            // Premiers appels → grands blocs. Derniers appels → blocs de 1 ou 2 éléments.
            while ((bloc = schedulerGuided.loopGetRange()) != null) {
                for (int j = bloc.start; j <= bloc.end; j++) {
                    fib.fibonacci(tableau[j]);
                }
            }
        }
    }


    // ================================================================
    // MAIN : point d'entrée du programme
    // ================================================================

    /**
     * Exécute d'abord la version séquentielle (référence), puis toutes
     * les stratégies parallèles, et affiche un tableau comparatif avec
     * le temps d'exécution et l'accélération obtenue pour chacune.
     */
    public static void main(String[] args) throws InterruptedException {

        System.out.println("=== Calcul de Fibonacci parallèle (" + numThreads + " threads) ===\n");

        // --- Version séquentielle ---
        // Sert de référence : on mesure son temps pour calculer l'accélération
        long debut = System.currentTimeMillis();
        for (int i = 0; i < size; i++) fib.fibonacci(tableau[i]);
        long tSeq = System.currentTimeMillis() - debut; // temps séquentiel de référence

        // --- Versions parallèles ---
        // Chaque méthode retourne le temps d'exécution en millisecondes
        long tStatic = staticScheduling();
        long tSelfK1 = selfScheduling(1);  // K=1 : blocs de 1 élément
        long tSelfK2 = selfScheduling(2);  // K=2 : blocs de 2 éléments
        long tSelfK4 = selfScheduling(4);  // K=4 : blocs de 4 éléments
        long tSelfK8 = selfScheduling(8);  // K=8 : blocs de 8 éléments
        long tGuided = guidedSelfScheduling();

        // --- Tableau comparatif ---
        // Accélération = tSeq / tParallele
        // Valeur idéale théorique avec 4 threads = 4,00
        System.out.println("+--------------------------------+----------+-------------+");
        System.out.println("|           Stratégie            |Temps (ms)|Accélération |");
        System.out.println("+--------------------------------+----------+-------------+");
        afficherLigne("Séquentiel",             tSeq,    tSeq);
        afficherLigne("Static Scheduling",      tStatic, tSeq);
        afficherLigne("Self Scheduling  K=1",   tSelfK1, tSeq);
        afficherLigne("Self Scheduling  K=2",   tSelfK2, tSeq);
        afficherLigne("Self Scheduling  K=4",   tSelfK4, tSeq);
        afficherLigne("Self Scheduling  K=8",   tSelfK8, tSeq);
        afficherLigne("Guided Self Scheduling", tGuided, tSeq);
        System.out.println("+--------------------------------+----------+-------------+");
    }

    /**
     * Affiche une ligne du tableau comparatif.
     *
     * @param nom   nom de la stratégie à afficher
     * @param temps temps d'exécution mesuré en millisecondes
     * @param tSeq  temps séquentiel de référence pour calculer l'accélération
     */
    static void afficherLigne(String nom, long temps, long tSeq) {
        double acceleration = (temps > 0) ? (double) tSeq / temps : 0.0;
        System.out.printf("| %-30s | %8d | x%-11.2f |%n", nom, temps, acceleration);
    }
}
