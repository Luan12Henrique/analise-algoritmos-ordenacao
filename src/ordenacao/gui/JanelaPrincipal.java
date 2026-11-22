package ordenacao.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import ordenacao.BenchmarkRunner;
import ordenacao.BubbleSort;
import ordenacao.Estatistica;
import ordenacao.GeradorDeDados;
import ordenacao.MergeSort;
import ordenacao.Ordenador;
import ordenacao.Padrao;
import ordenacao.QuickSort;
import ordenacao.Resultado;
import ordenacao.SelectionSort;

/**
 * JanelaPrincipal.java
 *
 * Janela principal da interface gráfica. Tem duas abas:
 *
 * 1. "Resultados do benchmark": mostra, só para LEITURA, os resultados do
 * benchmark oficial (results/resumo.csv): tabela e gráficos.
 * 2. "Demonstração ao vivo": roda uma versão pequena do benchmark (tamanhos
 * até 20 mil) para o algoritmo, o tamanho e o padrão escolhidos, com
 * barra de progresso.
 *
 * Regra do projeto: a interface NÃO interfere na medição. Os números do
 * artigo vêm do modo oficial, pela linha de comando (BenchmarkRunner), sem
 * interface. A demonstração roda numa SwingWorker (nunca na thread de
 * eventos), não grava nenhum arquivo e seus tempos não são oficiais.
 *
 * Para abrir: java -cp bin ordenacao.gui.JanelaPrincipal
 */
public class JanelaPrincipal extends JFrame {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final Path CSV_DADOS = Paths.get("data", "tornado_full.csv");
    private static final Path RESUMO = Paths.get("results", "resumo.csv");

    private static final int REPETICOES_DEMO = 5;
    private static final int AQUECIMENTOS_DEMO = 1;

    private final JComboBox<String> comboAlgoritmo = new JComboBox<>(
            new String[] { "Todos", "QuickSort", "MergeSort", "BubbleSort", "SelectionSort" });
    private final JComboBox<Integer> comboTamanho = new JComboBox<>(
            new Integer[] { 1_000, 5_000, 10_000, 20_000 });
    private final JComboBox<String> comboPadrao = new JComboBox<>(
            new String[] { "Todos", "Aleatório", "Ordenado", "Reverso" });
    private final JButton botao = new JButton("Rodar demonstração");
    private final JProgressBar barra = new JProgressBar(0, 100);
    private final JTextArea saida = new JTextArea();

    public JanelaPrincipal() {
        super("Análise de algoritmos de ordenação");

        JTabbedPane abas = new JTabbedPane();
        abas.addTab("Resultados do benchmark", criarAbaResultados());
        abas.addTab("Demonstração ao vivo", criarAbaDemo());
        add(abas);

        setSize(1050, 680);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
    }

    // ------------------------------------------------------------------
    // Aba 1: resultados oficiais (só leitura)
    // ------------------------------------------------------------------

    private JPanel criarAbaResultados() {
        JPanel aba = new JPanel(new BorderLayout());
        PainelResultados painel = new PainelResultados();
        try {
            painel.carregar(RESUMO);
            aba.add(painel, BorderLayout.CENTER);
        } catch (IOException e) {
            aba.add(new JLabel("<html><center>Não foi possível ler " + RESUMO
                    + ".<br>Rode o benchmark oficial antes: "
                    + "java -cp bin ordenacao.BenchmarkRunner</center></html>",
                    SwingConstants.CENTER), BorderLayout.CENTER);
        }
        return aba;
    }

    // ------------------------------------------------------------------
    // Aba 2: demonstração ao vivo
    // ------------------------------------------------------------------

    private JPanel criarAbaDemo() {
        JPanel controles = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        controles.add(new JLabel("Algoritmo:"));
        controles.add(comboAlgoritmo);
        controles.add(new JLabel("Tamanho:"));
        controles.add(comboTamanho);
        controles.add(new JLabel("Padrão:"));
        controles.add(comboPadrao);
        controles.add(botao);
        botao.addActionListener(e -> rodarDemo());

        saida.setEditable(false);
        saida.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        saida.setBorder(new EmptyBorder(8, 8, 8, 8));
        saida.setText("Escolha o algoritmo, o tamanho e o padrão e clique em "
                + "\"Rodar demonstração\".\n");

        barra.setStringPainted(true);
        JLabel aviso = new JLabel("Demonstração: tempos NÃO oficiais (rodam com a interface "
                + "aberta). Os números do artigo vêm do benchmark oficial.");
        aviso.setBorder(new EmptyBorder(4, 0, 0, 0));

        JPanel rodape = new JPanel(new BorderLayout());
        rodape.setBorder(new EmptyBorder(8, 10, 8, 10));
        rodape.add(barra, BorderLayout.CENTER);
        rodape.add(aviso, BorderLayout.SOUTH);

        JPanel aba = new JPanel(new BorderLayout());
        aba.add(controles, BorderLayout.NORTH);
        aba.add(new JScrollPane(saida), BorderLayout.CENTER);
        aba.add(rodape, BorderLayout.SOUTH);
        return aba;
    }

    /** Roda o benchmark pequeno numa SwingWorker, para a janela não travar. */
    private void rodarDemo() {
        botao.setEnabled(false);
        barra.setValue(0);
        saida.setText("Rodando...\n");

        final String algoritmo = (String) comboAlgoritmo.getSelectedItem();
        final int tamanho = (Integer) comboTamanho.getSelectedItem();
        final Padrao[] padroes = padroesEscolhidos();

        SwingWorker<List<Resultado>, Integer> trabalho = new SwingWorker<>() {
            @Override
            protected List<Resultado> doInBackground() throws Exception {
                // Tudo aqui roda FORA da thread de eventos.
                GeradorDeDados gerador = new GeradorDeDados();
                gerador.carregarLen(CSV_DADOS.toString());
                gerador.gerarBase(tamanho, 42);

                BenchmarkRunner runner = new BenchmarkRunner(gerador,
                        ordenadoresEscolhidos(algoritmo), new int[] { tamanho },
                        REPETICOES_DEMO, AQUECIMENTOS_DEMO, Long.MAX_VALUE, Set.of(),
                        fracao -> publish((int) Math.round(fracao * 100)), padroes);
                return runner.executar();
            }

            @Override
            protected void process(List<Integer> partes) {
                barra.setValue(partes.get(partes.size() - 1)); // atualiza a barra
            }

            @Override
            protected void done() {
                try {
                    mostrar(get(), tamanho);
                } catch (Exception e) {
                    saida.setText("Erro ao rodar a demonstração: " + e.getMessage()
                            + "\n(Rode a janela pela raiz do projeto, onde fica a pasta data.)");
                }
                botao.setEnabled(true);
            }
        };
        trabalho.execute();
    }

    private Padrao[] padroesEscolhidos() {
        switch ((String) comboPadrao.getSelectedItem()) {
            case "Aleatório":
                return new Padrao[] { Padrao.ALEATORIO };
            case "Ordenado":
                return new Padrao[] { Padrao.ORDENADO };
            case "Reverso":
                return new Padrao[] { Padrao.REVERSO };
            default:
                return Padrao.values();
        }
    }

    /** Cria instâncias NOVAS (cada algoritmo guarda os seus contadores). */
    private static List<Ordenador> ordenadoresEscolhidos(String nome) {
        List<Ordenador> lista = new ArrayList<>();
        if (nome.equals("Todos") || nome.equals("QuickSort")) {
            lista.add(new QuickSort());
        }
        if (nome.equals("Todos") || nome.equals("MergeSort")) {
            lista.add(new MergeSort());
        }
        if (nome.equals("Todos") || nome.equals("BubbleSort")) {
            lista.add(new BubbleSort());
        }
        if (nome.equals("Todos") || nome.equals("SelectionSort")) {
            lista.add(new SelectionSort());
        }
        return lista;
    }

    /** Mostra a média das repetições de cada (algoritmo, padrão). */
    private void mostrar(List<Resultado> resultados, int tamanho) {
        Map<String, List<Resultado>> grupos = new LinkedHashMap<>();
        for (Resultado r : resultados) {
            grupos.computeIfAbsent(r.getAlgoritmo() + "|" + r.getPadrao(),
                    k -> new ArrayList<>()).add(r);
        }

        NumberFormat inteiro = NumberFormat.getIntegerInstance(PT_BR);
        StringBuilder texto = new StringBuilder();
        texto.append(String.format(PT_BR,
                "Tamanho: %s | repetições: %d | aquecimento: %d%n%n",
                inteiro.format(tamanho), REPETICOES_DEMO, AQUECIMENTOS_DEMO));
        texto.append(String.format("%-15s %-10s %12s %16s %14s  %s%n",
                "Algoritmo", "Padrão", "Média (ms)", "Comparações", "Trocas", "Correto"));

        for (List<Resultado> grupo : grupos.values()) {
            double[] tempos = new double[grupo.size()];
            boolean corretas = true;
            for (int i = 0; i < tempos.length; i++) {
                tempos[i] = grupo.get(i).getTempoNs();
                corretas &= grupo.get(i).isOrdenado();
            }
            Resultado ultima = grupo.get(grupo.size() - 1);
            texto.append(String.format(PT_BR, "%-15s %-10s %12.3f %16s %14s  %s%n",
                    ultima.getAlgoritmo(), nomeDoPadrao(ultima.getPadrao()),
                    Estatistica.media(tempos) / 1e6,
                    inteiro.format(ultima.getComparacoes()),
                    inteiro.format(ultima.getTrocas()),
                    corretas ? "sim" : "NÃO"));
        }
        saida.setText(texto.toString());
        saida.setCaretPosition(0);
    }

    private static String nomeDoPadrao(Padrao p) {
        return switch (p) {
            case ALEATORIO -> "Aleatório";
            case ORDENADO -> "Ordenado";
            case REVERSO -> "Reverso";
        };
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new JanelaPrincipal().setVisible(true));
    }
}