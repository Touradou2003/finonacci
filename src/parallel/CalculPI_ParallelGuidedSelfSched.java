/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package parallel;

import java.util.logging.Level;
import java.util.logging.Logger;
import schedule.guidedSelfSchedule;


/**
 *
 * @author sicap
 */
public class CalculPI_ParallelGuidedSelfSched {
        final static int N = 2_000_000_000;
        static int numThreads=16;
        ///int p=N/numThreads;
        static int startLoop=1;
        static int endLoop=N;
        static guidedSelfSchedule guidedSelfSched;
        static int minSize=100;
    public static void main(String args[]) { //Thread principal
        long startTime = System.currentTimeMillis(); //Lancement du chrono        
        double pi = 1.0;
        
        //iii)Créer deux taches task1 et task2, qui sont des instances de la classe Task et qui, au moment de l’instanciation, prennent en paramètre les indexes de début et de fin issus de la partition des itérations de la boucle for à paralléliser.

        //Déclarartion de l'algorithme du static scheduling
        
        guidedSelfSched=new  guidedSelfSchedule(startLoop,endLoop,numThreads,minSize);
        Task[] task_array= new Task[numThreads];
        for(int i=0;i<numThreads;i++) {
            task_array[i]=new Task();
        }

          
        //iv) Créer 2 threads th1 et th2, qui sont des instances de la classe Thread et qui, au moment de l’instanciation, prennent en paramètre task1 et task2.

        Thread[] thread_array= new Thread[numThreads];
        for(int i=0;i<numThreads;i++){
            thread_array[i]= new Thread(task_array[i]);  
           /// thread_array[i].start();           
        }
        
        //v) Lancer les threads th1 et th2 (Fork), puis bloquer (join) le thread main le temps que th1 et th2 terminent leur exécution.

       for(int i=0;i<numThreads;i++){
            thread_array[i].start();
        }
       
              for(int i=0;i<numThreads;i++){
            try {
                thread_array[i].join();
            } catch (InterruptedException ex) {
                }
        }
        
        
        //vi)Une fois que le Thread main reprend la main, faire la somme(Reduction du résultat d'execution de Th1 et Th2) pi=pi+pi1+pi2
//        pi=pi+task1.pi+task2.pi+task3.pi+task4.pi;
        for(int i=0;i<numThreads;i++){
            pi=pi+task_array[i].pi;
        }
        
        long stopTime = System.currentTimeMillis();//Arret du chrono
        long elapsedTime = stopTime - startTime;
        System.out.println("PI= " + 4 * pi + " avec N=" + N + ""
                + " Temps d'exécution " + elapsedTime / 1000 + " s"); //Affichage du résultat et de la performance
    }
    
    
    //ii)Déclarer une classe dénommée Task qui implémente une interface Runnable et  Copier la boucle for à paralléliser et coller dans public void run(){}.
    static class Task implements Runnable{
        double pi=0.0;
        @Override
        public void run() {
             guidedSelfSchedule.LoopRange range;
          while((range=guidedSelfSched.loopGetRange())!=null){
              System.out.println(Thread.currentThread().getName()+" récupère index_debut:"+range.start+" index_fin:"+range.end);
            for (int i =range.start ; i <=range.end ; i++) {
                pi = pi + Math.pow(-1, i % 2) * 1.0 / (2.0 * ((double) i) + 1.0);
            }
          }
        }
    }
}
