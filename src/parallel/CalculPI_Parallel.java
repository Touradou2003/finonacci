/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package parallel;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 *
 * @author sicap
 */
public class CalculPI_Parallel {
    
    final static int N = 2_000_000_000;
    public static void main(String args[]) {//Thread princiapl
        long startTime = System.currentTimeMillis(); //Lancement du chrono        
        double pi = 1.0;
//////////////////////////////////////////
// i)Identifier la boucle for à paralléliser, ainsi que les indexes de début et de fin
        
        //iii)Créer deux taches Task1 et Task2
        Task task1= new Task(1,N/4);
        Task task2 = new Task((N/4)+1,N/2);
        Task task3= new Task((N/2)+1,3*(N/4));
        Task task4 = new Task(3*(N/4)+1,N);
        
        
        //iv) Créer 2 threads th1 et th2, 
        Thread th1= new Thread(task1);
        Thread th2= new Thread(task2);
        Thread th3= new Thread(task3);
        Thread th4= new Thread(task4);
        
        ///v) Lancer les threads1 th1 et th2 
        th1.start();
        th2.start();
        th3.start();
        th4.start();
        
        try {
            th1.join();
        } catch (InterruptedException ex) {}
        try {
            th2.join();
        } catch (InterruptedException ex) {}
        try {
            th3.join();
        } catch (InterruptedException ex) {}
        try {
            th4.join();
        } catch (InterruptedException ex) {}
        
        //vi)Une fois que le Thread main reprend la main, faire la somme
        pi=pi+task1.pi+task2.pi+task3.pi+task4.pi;
//////////////////////////////////////
        long stopTime = System.currentTimeMillis();//Arret du chrono
        long elapsedTime = stopTime - startTime;
        System.out.println("PI= " + 4 * pi + " avec N=" + N + ""
                + " Temps d'exécution " + elapsedTime / 1000 + " s"); //Affichage du résultat et de la performance
    }
    
    //ii)Déclarer une classe dénommée Task
    static class Task implements Runnable{
        double pi=0.0;
        int index_debut, index_fin;
        Task(int index_debut, int index_fin){
            this.index_debut=index_debut;
            this.index_fin=index_fin;
        }
        @Override
        public void run() {
            for (int i = index_debut; i <= index_fin; i++) {
                pi = pi + Math.pow(-1, i % 2) * 1.0 / (2.0 * ((double) i) + 1.0);
            }
        }
        
    }
    
}
