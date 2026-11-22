package ordenacao.gui;

import java.awt.BorderLayout;
import java.io.IOException;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import ordenacao.LeitorResultados;
import ordenacao.Padrao;

/**
 * PainelResultados.java
 *
 * Painel da interface gráfica que mostra os resultados do benchmark oficial.
 * Lê o results/resumo.csv (pelo LeitorResultados) e apresenta quatro abas:
 *   - Tabela: uma linha por (algoritmo, tamanho, padrão), com média e desvio
 *     em ms, comparações e trocas. Dá para ordenar clicando no cabeçalho;
 *   - Aleatório, Ordenado, Reverso: gráfico tempo x tamanho (PainelGrafico),
 *     com os dois eixos em escala logarítmica.
 *
 * Este painel só LÊ o CSV: não roda nenhum benchmark, então não interfere
 * na medição. Combinações puladas pelo limite de tempo aparecem como
 * "Não executado (limite)", sem número.
 */
public class PainelResultados extends JPanel {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    private static final String[] COLUNAS = {
        "Algoritmo", "Tamanho", "Padrão", "Execuções", "Média (ms)",
        "Desvio (ms)", "Comparações", "Trocas", "Corretas", "Status"
    };

    private final JLabel resumo = new JLabel(" ");
    private final JTabbedPane abas = new JTabbedPane();

    public PainelResultados() {
        super(new BorderLayout());
        resumo.setBorder(new EmptyBorder(8, 10, 8, 10));
        add(resumo, BorderLayout.NORTH);
        add(abas, BorderLayout.CENTER);
    }

    /** Lê o resumo.csv e (re)monta a tabela e os gráficos. */
    public void carregar(Path arquivo) throws IOException {
        List<LeitorResultados.Linha> linhas = LeitorResultados.lerResumo(arquivo);

        abas.removeAll();
        abas.addTab("Tabela", new JScrollPane(criarTabela(linhas)));
        for (Padrao p : Padrao.values()) {
            abas.addTab(nomeDoPadrao(p), new JScrollPane(new PainelGrafico(linhas, p)));
        }

        long puladas = linhas.stream().filter(l -> l.pulado).count();
        resumo.setText(linhas.size() + " combinações em " + arquivo + "  |  "
                + puladas + " não executadas (limite de tempo)");
    }

    private JTable criarTabela(List<LeitorResultados.Linha> linhas) {
        // Modelo não editável; o tipo de cada coluna faz a ordenação ser numérica.
        DefaultTableModel modelo = new DefaultTableModel(COLUNAS, 0) {
            @Override
            public boolean isCellEditable(int linha, int coluna) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int coluna) {
                switch (coluna) {
                    case 1: case 3:  return Integer.class;
                    case 4: case 5:  return Double.class;
                    case 6: case 7:  return Long.class;
                    default:         return String.class;
                }
            }
        };

        for (LeitorResultados.Linha l : linhas) {
            modelo.addRow(new Object[]{
                l.algoritmo,
                l.tamanho,
                nomeDoPadrao(l.padrao),
                l.pulado ? null : l.execucoes,
                l.pulado ? null : l.mediaNs / 1e6,     // ns -> ms
                l.pulado ? null : l.desvioNs / 1e6,
                l.pulado ? null : l.comparacoes,
                l.pulado ? null : l.trocas,
                l.pulado ? "—" : (l.todasCorretas ? "sim" : "NÃO"),
                l.pulado ? "Não executado (limite)" : "OK"
            });
        }

        JTable tabela = new JTable(modelo);
        tabela.setAutoCreateRowSorter(true);
        tabela.setFillsViewportHeight(true);
        tabela.setRowHeight(22);

        // Números alinhados à direita, no formato brasileiro; vazio vira "—".
        DefaultTableCellRenderer numerico = new DefaultTableCellRenderer() {
            @Override
            protected void setValue(Object valor) {
                setHorizontalAlignment(SwingConstants.RIGHT);
                if (valor == null) {
                    setText("—");
                } else if (valor instanceof Double) {
                    setText(String.format(PT_BR, "%,.3f", valor));
                } else {
                    setText(NumberFormat.getIntegerInstance(PT_BR).format(valor));
                }
            }
        };
        tabela.setDefaultRenderer(Integer.class, numerico);
        tabela.setDefaultRenderer(Double.class, numerico);
        tabela.setDefaultRenderer(Long.class, numerico);
        return tabela;
    }

    private static String nomeDoPadrao(Padrao p) {
        return switch (p) {
            case ALEATORIO -> "Aleatório";
            case ORDENADO  -> "Ordenado";
            case REVERSO   -> "Reverso";
        };
    }
}