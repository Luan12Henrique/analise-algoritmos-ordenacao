
package ordenacao;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * LeitorResultados.java
 *
 * Lê o results/resumo.csv (gerado pelo BenchmarkRunner) e devolve uma lista
 * de objetos Linha, um por (algoritmo, tamanho, padrão). É usado pelos
 * gráficos e pela interface gráfica, para os dois lerem o CSV do mesmo jeito.
 *
 * Colunas do resumo.csv:
 * algoritmo,tamanho,padrao,execucoes,media_ns,desvio_ns,comparacoes,trocas,
 * todas_corretas,status
 *
 * Combinações PULADAS pelo limite de tempo têm os campos numéricos vazios:
 * aqui ficam como pulado = true, mediaNs = NaN e contagens = -1.
 */
public class LeitorResultados {

    /** Uma linha do resumo.csv. */
    public static class Linha {
        public final String algoritmo;
        public final int tamanho;
        public final Padrao padrao;
        public final int execucoes;
        public final double mediaNs; // NaN se pulado
        public final double desvioNs; // NaN se pulado
        public final long comparacoes; // -1 se pulado
        public final long trocas; // -1 se pulado
        public final boolean todasCorretas;
        public final boolean pulado;

        public Linha(String algoritmo, int tamanho, Padrao padrao, int execucoes,
                double mediaNs, double desvioNs, long comparacoes, long trocas,
                boolean todasCorretas, boolean pulado) {
            this.algoritmo = algoritmo;
            this.tamanho = tamanho;
            this.padrao = padrao;
            this.execucoes = execucoes;
            this.mediaNs = mediaNs;
            this.desvioNs = desvioNs;
            this.comparacoes = comparacoes;
            this.trocas = trocas;
            this.todasCorretas = todasCorretas;
            this.pulado = pulado;
        }
    }

    /** Lê o resumo.csv e devolve todas as linhas, na ordem do arquivo. */
    public static List<Linha> lerResumo(Path arquivo) throws IOException {
        List<Linha> linhas = new ArrayList<>();
        List<String> texto = Files.readAllLines(arquivo);

        for (int i = 1; i < texto.size(); i++) { // i = 1 pula o cabeçalho
            String linha = texto.get(i);
            if (linha.isBlank()) {
                continue;
            }
            String[] c = linha.split(",", -1); // -1 mantém campos vazios
            boolean pulado = Resultado.PULADO_LIMITE.equals(c[9].trim());

            linhas.add(new Linha(
                    c[0].trim(),
                    Integer.parseInt(c[1].trim()),
                    Padrao.valueOf(c[2].trim()),
                    Integer.parseInt(c[3].trim()),
                    pulado ? Double.NaN : Double.parseDouble(c[4].trim()),
                    pulado ? Double.NaN : Double.parseDouble(c[5].trim()),
                    pulado ? -1 : Long.parseLong(c[6].trim()),
                    pulado ? -1 : Long.parseLong(c[7].trim()),
                    Boolean.parseBoolean(c[8].trim()),
                    pulado));
        }
        return linhas;
    }
}