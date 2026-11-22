package ordenacao;

/**
 * SelectionSort.java
 *
 * Selection Sort implementado pela equipe (sem usar sort da biblioteca).
 *
 * Ideia: a cada passo, encontra o menor elemento do trecho ainda não
 * ordenado e o troca com a primeira posição desse trecho.
 *
 * Faz SEMPRE n(n-1)/2 comparações, qualquer que seja a entrada (não tem
 * parada antecipada), mas poucas trocas: no máximo n-1.
 *
 * Não é estável: a troca entre posições distantes pode inverter a ordem
 * de elementos iguais.
 *
 * Complexidade: melhor, médio e pior O(n^2) em comparações; O(n) em
 * trocas. Memória extra: O(1).
 *
 * Contadores: comparação = cada comparação v[j] < v[menor]; troca = cada
 * troca de duas posições (não conta quando o menor já está no lugar).
 */
public class SelectionSort implements Ordenador {

    private long comparacoes;
    private long trocas;

    @Override
    public void ordenar(double[] v) {
        int n = v.length;
        for (int i = 0; i < n - 1; i++) {
            int menor = i; // índice do menor elemento visto até agora

            for (int j = i + 1; j < n; j++) {
                comparacoes++;
                if (v[j] < v[menor]) {
                    menor = j;
                }
            }

            if (menor != i) {
                double temp = v[i];
                v[i] = v[menor];
                v[menor] = temp;
                trocas++;
            }
        }
    }

    @Override
    public long getComparacoes() {
        return comparacoes;
    }

    @Override
    public long getTrocas() {
        return trocas;
    }

    @Override
    public void resetar() {
        comparacoes = 0;
        trocas = 0;
    }

    @Override
    public String nome() {
        return "SelectionSort";
    }
}