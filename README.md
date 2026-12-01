# Calcul Parallèle de Fibonacci — M2 GLSI SOIR 2026/2027

Projet de Travaux Pratiques sur le **calcul parallèle en Java**.  
Objectif : paralléliser le calcul de la suite de Fibonacci sur les éléments d'un tableau en utilisant trois stratégies d'ordonnancement : **Static Scheduling**, **Self Scheduling** et **Guided Self Scheduling**, avec un nombre fixe de **4 threads**.

---

## Table des matières

1. [Structure du projet](#structure-du-projet)
2. [Prérequis](#prérequis)
3. [Compilation et exécution](#compilation-et-exécution)
4. [Concepts fondamentaux](#concepts-fondamentaux)
   - [Suite de Fibonacci récursive](#suite-de-fibonacci-récursive)
   - [Parallélisation par threads](#parallélisation-par-threads)
   - [Le patron Fork / Join](#le-patron-fork--join)
   - [Problème de la section critique](#problème-de-la-section-critique)
5. [Stratégies d'ordonnancement](#stratégies-dordonnancement)
   - [Static Scheduling](#1-static-scheduling)
   - [Self Scheduling](#2-self-scheduling)
   - [Guided Self Scheduling](#3-guided-self-scheduling)
6. [Implémentation dans le code](#implémentation-dans-le-code)
   - [Les classes de scheduling (package `schedule`)](#les-classes-de-scheduling-package-schedule)
   - [CalculFibonacciParallel.java (package `parallel`)](#calculfibonacciparalleljava-package-parallel)
7. [Résultats et tableau comparatif](#résultats-et-tableau-comparatif)
8. [Analyse et interprétation](#analyse-et-interprétation)

---

## Structure du projet

```
src/
├── sequentiel/
│   ├── Fibonacci.java              ← Algorithme récursif de Fibonacci
│   ├── CalculFibonacci.java        ← Version séquentielle (référence)
│   └── CalculPI.java               ← Calcul de PI séquentiel
│
├── schedule/
│   ├── staticSchedule.java         ← Partitionnement statique des indices
│   ├── selfSchedule.java           ← Distribution dynamique par blocs de taille K
│   ├── guidedSelfSchedule.java     ← Distribution dynamique à taille décroissante
│   └── main.java                   ← Tests des schedulers
│
└── parallel/
    ├── CalculFibonacciParallel.java ← Version parallèle (toutes stratégies)
    ├── CalculPI_Parallel.java
    ├── CalculPI_Parallel_StaticSched.java
    ├── CalculPI_ParallelSelfSched.java
    └── CalculPI_ParallelGuidedSelfSched.java
```

---

## Prérequis

- **Java JDK 8 ou supérieur** installé et accessible dans le PATH
- Pas de dépendance externe (aucune bibliothèque tierce)

Vérifier l'installation :

```bash
java -version    # doit afficher "java version 1.8.x" ou supérieur
javac -version   # doit afficher "javac 1.8.x" ou supérieur
```

---

## Compilation et exécution

### Option 1 — En ligne de commande (terminal / invite de commandes)

> Toutes les commandes ci-dessous se lancent depuis le dossier **`src/`** du projet.

#### Étape 1 : se placer dans le dossier `src/`

```bash
# Sous Windows
cd chemin\vers\Esp_2026_2027_CalculParallel_M2GLSI_SOIR\src

# Sous Linux / macOS
cd chemin/vers/Esp_2026_2027_CalculParallel_M2GLSI_SOIR/src
```

#### Étape 2 : compiler dans l'ordre des dépendances

Les classes du package `schedule` et `sequentiel` doivent être compilées **avant** le package `parallel` car `CalculFibonacciParallel.java` les importe.

```bash
# 1. Compiler la classe Fibonacci (utilisée par tous)
javac sequentiel/Fibonacci.java

# 2. Compiler les trois schedulers (utilisés par le programme parallèle)
javac schedule/staticSchedule.java
javac schedule/selfSchedule.java
javac schedule/guidedSelfSchedule.java

# 3. Compiler le programme parallèle principal
javac -cp . parallel/CalculFibonacciParallel.java
```

**En une seule commande** (compile tout d'un coup) :

```bash
javac -cp . sequentiel/Fibonacci.java schedule/staticSchedule.java schedule/selfSchedule.java schedule/guidedSelfSchedule.java parallel/CalculFibonacciParallel.java
```

#### Étape 3 : exécuter le programme

```bash
# Toujours depuis le dossier src/
java -cp . parallel.CalculFibonacciParallel
```

> **Important** : le flag `-cp .` (classpath = répertoire courant) permet à Java de trouver
> les packages `sequentiel`, `schedule` et `parallel` dans les sous-dossiers.

#### Résultat attendu dans le terminal

```
=== Calcul de Fibonacci parallele (4 threads) ===

+--------------------------------+----------+-------------+
|           Strategie            |Temps (ms)|Acceleration |
+--------------------------------+----------+-------------+
| Sequentiel                     |    12140 | x1,00       |
| Static Scheduling              |     3687 | x3,29       |
| Self Scheduling  K=1           |     3988 | x3,04       |
| Self Scheduling  K=2           |     4592 | x2,64       |
| Self Scheduling  K=4           |     3401 | x3,57       |
| Self Scheduling  K=8           |     6291 | x1,93       |
| Guided Self Scheduling         |     3924 | x3,09       |
+--------------------------------+----------+-------------+
```

> Les temps varient selon la machine. L'accélération théorique maximale avec 4 threads est ×4.

---

### Option 2 — Avec NetBeans (IDE)

1. Ouvrir NetBeans
2. `File` → `Open Project` → sélectionner le dossier `Esp_2026_2027_CalculParallel_M2GLSI_SOIR`
3. NetBeans détecte automatiquement le projet Ant (`build.xml`)
4. Dans l'explorateur de projets, naviguer jusqu'à `parallel/CalculFibonacciParallel.java`
5. Clic droit sur le fichier → **Run File** (ou `Shift + F6`)
6. La sortie s'affiche dans la fenêtre *Output* en bas

Pour compiler sans exécuter : clic droit sur le projet → **Build** (ou `F11`).  
Les `.class` sont générés dans le dossier `build/classes/`.

---

### Problèmes courants

| Erreur | Cause | Solution |
|--------|-------|----------|
| `javac: command not found` | JDK non installé ou absent du PATH | Installer le JDK et l'ajouter au PATH |
| `error: package schedule does not exist` | Compilation lancée depuis le mauvais dossier | Se placer dans `src/` avant de compiler |
| `UnsupportedClassVersionError` | `javac` plus récent que `java` | Compiler avec `-source 8 -target 8` ou utiliser le même JDK pour compiler et exécuter |
| `ClassNotFoundException` | Exécution sans `-cp .` | Lancer avec `java -cp . parallel.CalculFibonacciParallel` |
| Exécution très longue | Valeurs du tableau trop grandes | Réduire les valeurs du tableau dans `CalculFibonacciParallel.java` (ex: `{35,...,38}`) |

---

## Concepts fondamentaux

### Suite de Fibonacci récursive

La suite de Fibonacci est définie par la récurrence :

```
F(0) = 0
F(1) = 1
F(n) = F(n-1) + F(n-2)   pour n ≥ 2
```

L'implémentation utilisée (`Fibonacci.java`) est **récursive naïve** :

```java
public long fibonacci(int n) {
    if (n == 0) return 0;
    if (n == 1) return 1;
    return fibonacci(n - 1) + fibonacci(n - 2);
}
```

**Complexité temporelle : O(φⁿ)** où φ ≈ 1,618 (nombre d'or).  
Chaque appel génère deux appels récursifs → arbre d'appels exponentiel.  
Pour n = 40 : environ 2 × F(41) ≈ 330 millions d'appels récursifs.

> Cette complexité élevée rend le calcul coûteux, ce qui **justifie la parallélisation** : chaque élément du tableau peut être calculé indépendamment des autres.

---

### Parallélisation par threads

L'idée centrale est de **répartir la boucle** séquentielle entre plusieurs threads :

```java
// Boucle séquentielle à paralléliser
for (int i = 0; i < size; i++) {
    fib.fibonacci(tableau[i]);
}
```

Chaque itération est **indépendante** (le résultat de `fib.fibonacci(tableau[i])` ne dépend pas des autres itérations), ce qui rend la parallélisation directe et sans condition de course sur les données calculées.

Chaque thread Java est une unité d'exécution légère gérée par la JVM et mappée sur un thread système. Sur une machine multi-cœurs, plusieurs threads s'exécutent **physiquement en parallèle**.

---

### Le patron Fork / Join

Toutes les stratégies suivent le même schéma en trois phases :

```
Thread principal
      │
      ├─── FORK ──→ Thread 1 ──→ [ calcule son bloc ]
      ├─── FORK ──→ Thread 2 ──→ [ calcule son bloc ]
      ├─── FORK ──→ Thread 3 ──→ [ calcule son bloc ]
      ├─── FORK ──→ Thread 4 ──→ [ calcule son bloc ]
      │
      └─── JOIN ──→ attend que tous aient terminé
```

En Java :

```java
// FORK : lancement en parallèle
for (Thread t : threads) t.start();

// JOIN : attente de la fin de tous les threads
for (Thread t : threads) t.join();
```

`t.join()` bloque le thread principal jusqu'à ce que `t` ait terminé son exécution. Sans `join()`, le programme principal se terminerait avant les threads de calcul.

---

### Problème de la section critique

La boucle est répartie via un **scheduler partagé** entre tous les threads. Quand plusieurs threads demandent simultanément un bloc d'indices, il faut éviter qu'ils reçoivent le même bloc (accès concurrent au compteur `curLoop`).

La solution : le mot-clé `synchronized` sur la méthode `loopGetRange()`.

```java
public synchronized LoopRange loopGetRange() {
    // Un seul thread à la fois peut entrer ici
    ...
}
```

`synchronized` garantit l'**exclusion mutuelle** : un seul thread peut exécuter cette méthode à la fois. Les autres threads attendent leur tour. Cela transforme `loopGetRange()` en **section critique** sûre.

---

## Stratégies d'ordonnancement

### 1. Static Scheduling

#### Principe

La répartition des indices est calculée **une seule fois, avant le lancement des threads**, de façon statique. Les indices `[0, size-1]` sont divisés en `numThreads` blocs de taille égale (ou quasi-égale si la division n'est pas entière).

```
16 indices, 4 threads → blocs de taille 4
Thread 1 : [0,  3]
Thread 2 : [4,  7]
Thread 3 : [8, 11]
Thread 4 : [12, 15]
```

Chaque thread appelle `loopGetRange()` **une seule fois** et travaille ensuite de façon totalement autonome.

#### Avantages
- **Overhead minimal** : un seul appel `synchronized` par thread.
- Simple et prévisible.

#### Inconvénients
- **Load imbalance** possible : si les tâches ont des durées très différentes, certains threads finissent bien avant les autres et restent inactifs pendant que les autres travaillent encore. Le temps total est dicté par le thread le plus chargé.

---

### 2. Self Scheduling

#### Principe

Les indices ne sont **pas pré-assignés**. Chaque thread, dès qu'il est libre, demande un nouveau bloc de **K indices consécutifs** au scheduler. Le scheduler distribue les blocs à la demande jusqu'à épuisement de tous les indices.

```
16 indices, K=4, 4 threads (exemple d'exécution) :
Thread 1 demande → reçoit [0, 3]  → calcule → demande → null → termine
Thread 2 demande → reçoit [4, 7]  → calcule → demande → null → termine
Thread 3 demande → reçoit [8, 11] → calcule → demande → null → termine
Thread 4 demande → reçoit [12,15] → calcule → demande → null → termine
```

#### Effet du paramètre K

| K | Taille du bloc | Nbre d'appels sync | Équilibre de charge |
|---|---------------|-------------------|---------------------|
| 1 | 1 élément     | 16 appels          | Parfait             |
| 2 | 2 éléments    | 8 appels           | Très bon            |
| 4 | 4 éléments    | 4 appels           | Bon                 |
| 8 | 8 éléments    | 2 appels           | Faible (2 threads inactifs) |

**K = 1** : chaque thread prend un seul élément à la fois → distribution parfaite, mais beaucoup d'appels `synchronized` → overhead de synchronisation élevé.

**K grand** : peu de synchronisations, mais risque que certains threads reçoivent plus de travail que d'autres → déséquilibre.

**K optimal** ≈ `size / numThreads` = 16/4 = **4** dans ce projet.

#### Avantages
- Meilleure adaptation aux charges hétérogènes que le Static Scheduling.
- Un thread rapide prend automatiquement plus de blocs.

#### Inconvénients
- Overhead de synchronisation répété (d'autant plus que K est petit).

---

### 3. Guided Self Scheduling

#### Principe

Variante améliorée du Self Scheduling où la **taille des blocs décroît progressivement** au fil de l'exécution selon la formule :

```
taille_bloc = max( indices_restants / numThreads , minSize )
```

- **Au début** : les blocs sont grands → peu de synchronisations, faible overhead.
- **À la fin** : les blocs sont petits → meilleure répartition de la charge résiduelle.

```
16 indices, numThreads=4, minSize=1 :
Appel 1 : step = (16-(-1)+1)/4 = 4 → bloc [0,  3]
Appel 2 : step = (16-3+1) /4  = 3 → bloc [4,  6]  (arrondi)
Appel 3 : step = (16-6+1) /4  = 2 → bloc [7,  8]
...
```

#### Avantages
- **Combine le meilleur des deux** : peu d'overhead au début (grands blocs) et bonne répartition à la fin (petits blocs).
- Particulièrement efficace quand les temps de calcul sont **hétérogènes et imprévisibles**.

#### Inconvénients
- Légèrement plus complexe à implémenter.
- Peut ne pas être meilleur que Self K=1 si toutes les tâches ont exactement la même durée.

---

## Implémentation dans le code

### Les classes de scheduling (package `schedule`)

#### `staticSchedule.java`

```java
public class staticSchedule {
    public int startLoop, curLoop, endLoop, numThreads;
    public int step, modulo;

    public staticSchedule(int startLoop, int endLoop, int numThreads) {
        int numIterations = endLoop - startLoop + 1;
        curLoop = startLoop - 1;          // curseur initialisé avant le premier indice
        step    = numIterations / numThreads; // taille de chaque bloc
        modulo  = numIterations % numThreads; // reste distribué 1 par 1 aux premiers threads
        ...
    }

    public synchronized LoopRange loopGetRange() {
        if (curLoop >= endLoop) return null;   // tous les indices distribués
        LoopRange range = new LoopRange();
        range.start = curLoop + 1;
        curLoop    += step;
        if (modulo > 0) { curLoop++; modulo--; } // distribution du reste
        range.end   = (curLoop < endLoop) ? curLoop : endLoop;
        return range;
    }
}
```

Le constructeur pré-calcule la taille de chaque bloc (`step`). Si la division n'est pas entière, les premiers threads reçoivent un élément supplémentaire grâce au mécanisme `modulo`.

---

#### `selfSchedule.java`

```java
public class selfSchedule {
    // Champs STATIQUES : partagés entre toutes les instances
    public static int startLoop, curLoop, endLoop;
    static int step; // = K, taille fixe des blocs

    public selfSchedule(int startLoop, int endLoop, int groupSize) {
        curLoop = startLoop - 1; // réinitialise le curseur pour ce test
        ...
        step = groupSize;        // K
    }

    public static synchronized LoopRange loopGetRange() {
        if (curLoop >= endLoop) return null;
        LoopRange range = new LoopRange();
        range.start = curLoop + 1;
        curLoop    += step;
        range.end   = (curLoop < endLoop) ? curLoop : endLoop;
        return range;
    }
}
```

> **Note importante** : les champs sont `static`, donc partagés entre tous les objets de la classe. Créer un nouveau `selfSchedule(...)` réinitialise ces champs via le constructeur. C'est pourquoi les tests K=1, K=2, K=4, K=8 fonctionnent correctement en séquence.

---

#### `guidedSelfSchedule.java`

```java
public class guidedSelfSchedule {
    public int startLoop, curLoop, endLoop, numThreads, minSize;

    public guidedSelfSchedule(int startLoop, int endLoop, int numThreads, int minSize) {
        curLoop = startLoop - 1;
        ...
    }

    public synchronized LoopRange loopGetRange() {
        if (curLoop >= endLoop) return null;
        LoopRange range = new LoopRange();
        range.start = curLoop + 1;
        // taille décroissante : indices_restants / numThreads (au moins minSize)
        int step = (endLoop - curLoop + 1) / numThreads;
        curLoop  += (step > minSize) ? step : minSize;
        range.end = (curLoop < endLoop) ? curLoop : endLoop;
        return range;
    }
}
```

---

### `CalculFibonacciParallel.java` (package `parallel`)

Ce fichier centralise les trois stratégies et produit le tableau comparatif.

#### Données partagées

```java
static final int[] tableau = {38, 39, 40, 41, 38, 39, 40, 41,
                               38, 39, 40, 41, 38, 39, 40, 41};
static final int size       = tableau.length; // 16 éléments
static final int numThreads = 4;
static final Fibonacci fib  = new Fibonacci(); // thread-safe (aucun état d'instance)
```

L'objet `fib` est partagé entre tous les threads. C'est **sûr** car la méthode `fibonacci(n)` n'utilise que des variables locales (paramètre `n`, variables `x` et `y`) : aucun état mutable partagé.

#### Structure commune aux trois stratégies

Chaque stratégie suit le même patron en 4 étapes :

```java
static long runXxxSched(...) throws InterruptedException {
    // 1. Créer et initialiser le scheduler
    xxxSched = new xxxSchedule(...);

    // 2. Créer les tâches (Runnable) et les threads
    Task_Xxx[] tasks   = new Task_Xxx[numThreads];
    Thread[]   threads = new Thread[numThreads];
    for (int i = 0; i < numThreads; i++) tasks[i]   = new Task_Xxx();
    for (int i = 0; i < numThreads; i++) threads[i] = new Thread(tasks[i]);

    // 3. Démarrer le chronomètre et lancer les threads (FORK)
    long start = System.currentTimeMillis();
    for (Thread t : threads) t.start();

    // 4. Attendre la fin de tous les threads (JOIN) et retourner le temps
    for (Thread t : threads) t.join();
    return System.currentTimeMillis() - start;
}
```

#### Les classes internes `Task_*` (Runnable)

Chaque stratégie possède sa propre classe interne qui implémente `Runnable`.  
La méthode `run()` est le code que **chaque thread exécute** :

```java
static class Task_Static implements Runnable {
    @Override
    public void run() {
        staticSchedule.LoopRange range;
        // Tant qu'il reste des indices à traiter
        while ((range = staticSched.loopGetRange()) != null) {
            for (int j = range.start; j <= range.end; j++) {
                fib.fibonacci(tableau[j]); // calcul effectif
            }
        }
        // loopGetRange() retourne null → thread termine naturellement
    }
}
```

Le même schéma s'applique à `Task_Self` (avec `selfSched.loopGetRange()`) et à `Task_Guided` (avec `guidedSched.loopGetRange()`).

#### Mesure de l'accélération dans `main()`

```java
// Référence séquentielle
long seqStart = System.currentTimeMillis();
for (int i = 0; i < size; i++) fib.fibonacci(tableau[i]);
long seqTime = System.currentTimeMillis() - seqStart;

// Tests parallèles
long statTime = runStaticSched();
long k1Time   = runSelfSched(1);
...

// Accélération = Temps_séquentiel / Temps_parallèle
// Valeur idéale théorique avec 4 threads = 4,00 (loi d'Amdahl)
```

---

## Résultats et tableau comparatif

Résultats obtenus sur machine locale (4 cœurs physiques) :

```
+--------------------------------+----------+-------------+
|           Strategie            |Temps (ms)|Acceleration |
+--------------------------------+----------+-------------+
| Sequentiel                     |    12140 | x1.00       |
| Static Scheduling              |     3687 | x3.29       |
| Self Scheduling  K=1           |     3988 | x3.04       |
| Self Scheduling  K=2           |     4592 | x2.64       |
| Self Scheduling  K=4           |     3401 | x3.57       |
| Self Scheduling  K=8           |     6291 | x1.93       |
| Guided Self Scheduling         |     3924 | x3.09       |
+--------------------------------+----------+-------------+
```

---

## Analyse et interprétation

### Accélération théorique maximale

Avec 4 threads, la **loi d'Amdahl** donne un maximum théorique de **×4,00**.  
Aucune stratégie ne l'atteint exactement à cause de :
- L'overhead de création et synchronisation des threads.
- Les accès `synchronized` répétés sur le scheduler.
- La contention de cache entre cœurs (les threads partagent le même objet `fib`).

---

### Static Scheduling (×3,29)

Le tableau étant composé de 4 copies identiques de `{38,39,40,41}`, chaque thread reçoit exactement les mêmes valeurs → charge naturellement équilibrée.  
L'accélération est bonne et l'overhead minimal (4 appels `synchronized` seulement).

---

### Self Scheduling K=1 (×3,04)

Chaque thread prend un élément à la fois → 16 appels `synchronized`.  
La synchronisation répétée introduit un overhead qui dégrade légèrement la performance par rapport au Static Scheduling, malgré un équilibre de charge parfait.

---

### Self Scheduling K=2 (×2,64)

Les blocs de 2 éléments consécutifs créent une légère asymétrie.  
Exemple : bloc `{38,39}` (calculs légers) vs bloc `{40,41}` (calculs lourds).  
Le déséquilibre de charge est plus visible qu'avec K=1.

---

### Self Scheduling K=4 (×3,57 — meilleur résultat)

Chaque thread reçoit exactement `{38,39,40,41}` → charge parfaitement équilibrée **ET** seulement 4 appels `synchronized`.  
C'est le meilleur compromis synchronisation/équilibre pour ce tableau spécifique.  
**Règle générale** : K optimal ≈ `size / numThreads` = 16/4 = **4**.

---

### Self Scheduling K=8 (×1,93 — pire résultat)

Avec K=8 et 16 éléments, seulement **2 blocs** sont distribués.  
2 threads travaillent chacun sur 8 éléments, les 2 autres **restent inactifs** toute la durée.  
Sous-utilisation grave des ressources → accélération seulement ×1,93.  
**Règle** : K ne doit pas dépasser `size / numThreads`, sinon certains threads ne reçoivent aucun travail.

---

### Guided Self Scheduling (×3,09)

Performance intermédiaire entre Static et Self K=1.  
Pour un tableau **homogène** (tâches de durées similaires), le Guided n'apporte pas d'avantage décisif.  
Son intérêt est maximal lorsque les durées de calcul sont **hétérogènes et imprévisibles** : les grands blocs initiaux réduisent l'overhead, et les petits blocs finaux répartissent la charge résiduelle efficacement.

---

### Synthèse

| Critère                        | Meilleure stratégie     |
|-------------------------------|------------------------|
| Accélération maximale          | Self Scheduling K=4 (×3,57) |
| Moins d'overhead de synchro    | Static Scheduling       |
| Meilleure adaptabilité         | Guided Self Scheduling  |
| À éviter                       | Self K=8 (K > size/P)   |

> **Conclusion générale** : pour un tableau de N éléments et P threads, choisir K ≈ N/P donne souvent les meilleures performances en Self Scheduling. Le Guided Self Scheduling est préférable dès que les charges de calcul sont irrégulières ou difficiles à prévoir.
