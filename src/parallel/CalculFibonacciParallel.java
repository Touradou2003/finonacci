package parallel;

import schedule.staticSchedule;
import schedule.selfSchedule;
import schedule.guidedSelfSchedule;
import sequentiel.Fibonacci;

/**
 * Calcul parallele de Fibonacci sur un tableau en utilisant 3 strategies
 * d'ordonnancement : Static Scheduling, Self Scheduling, Guided Self Scheduling.
 * Nombre de threads fixe a 4.
 *
 * Principe commun a toutes les strategies :
 *   - On parallelise la boucle : for(i=0; i<size; i++) fib.fibonacci(tableau[i])
 *   - Chaque thread recupere dynamiquement (ou statiquement) un bloc d'indices
 *     aupres du scheduler, puis calcule le Fibonacci de chaque element du bloc.
 *   - Le scheduler garantit qu'aucun indice n'est traite deux fois (acces synchronise).
 *
 * NOTE sur le tableau : l'array original {45,...,60} est impraticable avec
 * l'algorithme recursif naif (fib(60) requiert ~10^12 appels recursifs, soit
 * plusieurs heures de calcul). On utilise des valeurs entre 38 et 41 qui
 * produisent des temps mesurables (~12 s en sequentiel sur 4 threads).
 */
public class CalculFibonacciParallel {

    // --- Donnees partagees entre tous les threads ---

    // Tableau des 16 valeurs dont on calcule le Fibonacci.
    // 4 repetitions de {38,39,40,41} pour une charge homogene et comparable.
    static final int[] tableau = {38, 39, 40, 41, 38, 39, 40, 41,
                                  38, 39, 40, 41, 38, 39, 40, 41};

    static final int size       = tableau.length; // nombre total d'elements : 16
    static final int numThreads = 4;              // nombre de threads impose par le TP

    // Instance unique de Fibonacci partagee entre tous les threads.
    // Thread-safe : la methode fibonacci() n'utilise que des variables locales
    // (pas d'etat d'instance), donc plusieurs threads peuvent l'appeler en meme temps.
    static final Fibonacci fib = new Fibonacci();


    // =========================================================
    //  STRATEGIE 1 : STATIC SCHEDULING
    // =========================================================
    //
    // Principe : avant le lancement des threads, on divise les indices [0, size-1]
    // en numThreads blocs de taille fixe (size/numThreads).
    // Chaque thread appelle loopGetRange() une seule fois pour connaitre son bloc,
    // puis travaille de maniere totalement independante.
    //
    // Avantage : zero contention pendant l'execution (un seul appel synchronise).
    // Inconvenient : si les taches ont des durees differentes, certains threads
    //   finissent avant les autres -> desequilibre de charge (load imbalance).
    // =========================================================

    // Reference partagee au scheduler static (accessible par les threads internes)
    static staticSchedule staticSched;

    static long runStaticSched() throws InterruptedException {
        // Partitionne [0, size-1] en numThreads blocs de taille egale.
        // Ex. : 16 elements / 4 threads -> blocs [0,3], [4,7], [8,11], [12,15]
        staticSched = new staticSchedule(0, size - 1, numThreads);

        // Creation des taches (Runnable) et des threads associes
        Task_Static[] tasks   = new Task_Static[numThreads];
        Thread[]      threads = new Thread[numThreads];
        for (int i = 0; i < numThreads; i++) tasks[i]   = new Task_Static();
        for (int i = 0; i < numThreads; i++) threads[i] = new Thread(tasks[i]);

        // Demarrage du chronometre AVANT le fork (lancement des threads)
        long start = System.currentTimeMillis();

        // FORK : lancement de tous les threads en parallele
        for (Thread t : threads) t.start();

        // JOIN : le thread principal attend que tous les threads aient termine
        for (Thread t : threads) t.join();

        // Retourne le temps ecoule en millisecondes (inclut creation + execution)
        return System.currentTimeMillis() - start;
    }

    // Tache executee par chaque thread en Static Scheduling
    static class Task_Static implements Runnable {
        @Override
        public void run() {
            staticSchedule.LoopRange range;

            // Chaque thread demande son bloc d'indices au scheduler.
            // loopGetRange() est synchronized : un seul thread y entre a la fois.
            // En static scheduling, chaque thread ne recoit qu'un seul bloc
            // (apres quoi loopGetRange() retourne null).
            while ((range = staticSched.loopGetRange()) != null) {
                // Traitement de tous les indices du bloc recu
                for (int j = range.start; j <= range.end; j++) {
                    // Calcul recursif de Fibonacci pour l'element tableau[j]
                    fib.fibonacci(tableau[j]);
                }
            }
        }
    }


    // =========================================================
    //  STRATEGIE 2 : SELF SCHEDULING (groupSize = K)
    // =========================================================
    //
    // Principe : les indices ne sont pas pre-assignes. Chaque thread, lorsqu'il
    // est libre, demande au scheduler un nouveau bloc de K indices consecutifs.
    // Le scheduler distribue les blocs a la demande jusqu'a epuisement.
    //
    // Parametre K :
    //   - K petit (K=1) : tres bonne repartition de charge, mais beaucoup
    //     d'appels synchronises -> overhead de synchronisation eleve.
    //   - K grand (K=8) : peu d'appels synchronises, mais risque de desequilibre
    //     si certains blocs contiennent des taches plus longues que d'autres.
    //   - K optimal (ici K=4) : equilibre entre overhead et repartition.
    //
    // Note : selfSchedule utilise des champs STATIQUES, donc un seul scheduler
    // peut exister a la fois. Chaque appel a new selfSchedule(...) reinitialise
    // les champs statiques pour le prochain test.
    // =========================================================

    // Reference partagee au scheduler self (champs statiques dans selfSchedule)
    static selfSchedule selfSched;

    static long runSelfSched(int K) throws InterruptedException {
        // Initialise le scheduler avec le groupSize K.
        // Les champs statiques de selfSchedule (curLoop, endLoop, step) sont
        // reinitialises ici, ce qui permet d'enchainer les tests K=1,2,4,8.
        selfSched = new selfSchedule(0, size - 1, K);

        Task_Self[] tasks   = new Task_Self[numThreads];
        Thread[]    threads = new Thread[numThreads];
        for (int i = 0; i < numThreads; i++) tasks[i]   = new Task_Self();
        for (int i = 0; i < numThreads; i++) threads[i] = new Thread(tasks[i]);

        long start = System.currentTimeMillis();
        for (Thread t : threads) t.start();  // FORK
        for (Thread t : threads) t.join();   // JOIN
        return System.currentTimeMillis() - start;
    }

    // Tache executee par chaque thread en Self Scheduling
    static class Task_Self implements Runnable {
        @Override
        public void run() {
            selfSchedule.LoopRange range;

            // Le thread demande un bloc de K indices au scheduler tant qu'il en reste.
            // loopGetRange() est synchronized : garantit qu'aucun indice n'est
            // distribue deux fois meme si plusieurs threads appellent simultanement.
            while ((range = selfSched.loopGetRange()) != null) {
                for (int j = range.start; j <= range.end; j++) {
                    fib.fibonacci(tableau[j]);
                }
            }
            // Quand loopGetRange() retourne null, tous les indices ont ete distribues :
            // le thread termine naturellement.
        }
    }


    // =========================================================
    //  STRATEGIE 3 : GUIDED SELF SCHEDULING
    // =========================================================
    //
    // Principe : variante amelioree du Self Scheduling. La taille des blocs
    // distribues n'est pas fixe : elle decroit progressivement au fil de
    // l'execution selon la formule :
    //
    //     step = max( (indices_restants / numThreads) , minSize )
    //
    // - Au debut : grands blocs -> peu de synchronisations -> faible overhead.
    // - A la fin : petits blocs -> meilleure repartition de la charge residuelle.
    //
    // Avantage : combine les benefices du static (peu de synchro au debut) et
    // du self K=1 (bonne repartition a la fin).
    // =========================================================

    // Reference partagee au scheduler guided (champs d'instance, non statiques)
    static guidedSelfSchedule guidedSched;

    static long runGuidedSelfSched() throws InterruptedException {
        // minSize=1 : la taille minimale d'un bloc est 1 element.
        // Les premiers blocs seront grands (ici size/numThreads = 4),
        // puis decroissent jusqu'a 1.
        guidedSched = new guidedSelfSchedule(0, size - 1, numThreads, 1);

        Task_Guided[] tasks   = new Task_Guided[numThreads];
        Thread[]      threads = new Thread[numThreads];
        for (int i = 0; i < numThreads; i++) tasks[i]   = new Task_Guided();
        for (int i = 0; i < numThreads; i++) threads[i] = new Thread(tasks[i]);

        long start = System.currentTimeMillis();
        for (Thread t : threads) t.start();  // FORK
        for (Thread t : threads) t.join();   // JOIN
        return System.currentTimeMillis() - start;
    }

    // Tache executee par chaque thread en Guided Self Scheduling
    static class Task_Guided implements Runnable {
        @Override
        public void run() {
            guidedSelfSchedule.LoopRange range;

            // Chaque appel a loopGetRange() retourne un bloc de taille decroissante.
            // loopGetRange() est synchronized pour eviter les acces concurrents
            // au compteur curLoop partage.
            while ((range = guidedSched.loopGetRange()) != null) {
                for (int j = range.start; j <= range.end; j++) {
                    fib.fibonacci(tableau[j]);
                }
            }
        }
    }


    // =========================================================
    //  MAIN : mesure sequentielle + toutes les strategies paralleles
    // =========================================================
    public static void main(String[] args) throws InterruptedException {

        System.out.println("=== Calcul de Fibonacci parallele (" + numThreads + " threads) ===");
        System.out.println();

        // ----------------------------------------------------------
        // EXECUTION SEQUENTIELLE (reference pour le calcul d'acceleration)
        // ----------------------------------------------------------
        // Meme boucle que CalculFibonacci.java, mais en utilisant tableau[i]
        // (valeur de l'element) plutot que i (indice) pour un calcul significatif.
        long seqStart = System.currentTimeMillis();
        for (int i = 0; i < size; i++) fib.fibonacci(tableau[i]);
        long seqTime = System.currentTimeMillis() - seqStart;

        // ----------------------------------------------------------
        // EXECUTIONS PARALLELES (une par strategie, en sequentiel pour comparer)
        // ----------------------------------------------------------
        long statTime = runStaticSched();   // Static Scheduling
        long k1Time   = runSelfSched(1);    // Self Scheduling K=1 (bloc de 1 element)
        long k2Time   = runSelfSched(2);    // Self Scheduling K=2 (blocs de 2 elements)
        long k4Time   = runSelfSched(4);    // Self Scheduling K=4 (blocs de 4 elements)
        long k8Time   = runSelfSched(8);    // Self Scheduling K=8 (blocs de 8 elements)
        long guidTime = runGuidedSelfSched(); // Guided Self Scheduling

        // ----------------------------------------------------------
        // TABLEAU COMPARATIF
        // Acceleration = Temps_sequentiel / Temps_parallele
        // Valeur ideale avec 4 threads = 4.0 (loi d'Amdahl sans partie sequentielle)
        // ----------------------------------------------------------
        System.out.println("+--------------------------------+----------+-------------+");
        System.out.println("|           Strategie            |Temps (ms)|Acceleration |");
        System.out.println("+--------------------------------+----------+-------------+");
        printRow("Sequentiel",              seqTime,  seqTime);
        printRow("Static Scheduling",       statTime, seqTime);
        printRow("Self Scheduling  K=1",    k1Time,   seqTime);
        printRow("Self Scheduling  K=2",    k2Time,   seqTime);
        printRow("Self Scheduling  K=4",    k4Time,   seqTime);
        printRow("Self Scheduling  K=8",    k8Time,   seqTime);
        printRow("Guided Self Scheduling",  guidTime, seqTime);
        System.out.println("+--------------------------------+----------+-------------+");
    }

    // Affiche une ligne du tableau : nom, temps, et acceleration par rapport au sequentiel
    static void printRow(String name, long time, long seqTime) {
        double accel = (time > 0) ? (double) seqTime / time : 0.0;
        System.out.printf("| %-30s | %8d | x%-11.2f |%n", name, time, accel);
    }
}
