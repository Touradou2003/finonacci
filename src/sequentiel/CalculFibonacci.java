/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package sequentiel;

/**
 *
 * @author sicap
 */
public class CalculFibonacci {
    static int [] tableau={45,46,47,48,49,50,51,52,53,54,55,56,57,58,59,60};
    static int size;
    static Fibonacci fib= new Fibonacci();
    
    public static void main(String []args){
        long startTime = System.currentTimeMillis();
        size=tableau.length;
        //parcourrir les éléments d'un tableau, puis calculer le fibonacci de chaque élément du tableau
        for(int i=0;i<size;i++) fib.fibonacci(i);
        long stopTime = System.currentTimeMillis();
        long elapsedTime = stopTime - startTime;
        System . out . println ( " Temps d'exécution: "+elapsedTime+ " ms" ) ;
    }
    
}
