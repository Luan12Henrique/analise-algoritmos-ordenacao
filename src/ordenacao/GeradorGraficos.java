package ordenacao;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import javax.imageio.ImageIO;
import ordenacao.gui.PainelGrafico;

/**
 * GeradorGraficos.java
 *
 * Gera os gráficos do artigo (um PNG por padrão de entrada) a partir do
 * resumo.csv, sem abrir janela. Usa o mesmo PainelGrafico da interface
 * gráfica, então o gráfico do artigo e o da tela são idênticos.
 *
 * Uso (na raiz do projeto):
 * java -cp bin ordenacao.GeradorGraficos lê results/resumo.csv,
 * grava em results/graficos/
 * java -cp bin ordenacao.GeradorGraficos rapido lê results/rapido/resumo.csv,
 * grava em results/rapido/graficos/
 */
public class GeradorGraficos {

    public static void main(String[] args) throws Exception {
        boolean rapido = args.length > 0 && args[0].equals("rapido");
        Path pasta = rapido ? Paths.get("results", "rapido") : Paths.get("results");
        Path saida = pasta.resolve("graficos");
        Files.createDirectories(saida);

        List<LeitorResultados.Linha> linhas = LeitorResultados.lerResumo(pasta.resolve("resumo.csv"));

        for (Padrao p : Padrao.values()) {
            PainelGrafico painel = new PainelGrafico(linhas, p);
            File arquivo = saida.resolve("tempo_" + p.name().toLowerCase() + ".png").toFile();
            ImageIO.write(painel.paraImagem(1000, 580), "png", arquivo);
            System.out.println("Gravado: " + arquivo.getPath());
        }
    }
}