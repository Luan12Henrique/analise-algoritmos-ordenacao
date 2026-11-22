package ordenacao.gui;

import ordenacao.LeitorResultados;
import ordenacao.Padrao;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.JPanel;

/**
 * PainelGrafico.java
 *
 * Desenha, com Graphics2D, o gráfico "tempo x tamanho da entrada" de UM
 * padrão de entrada (aleatório, ordenado ou reverso), com uma linha por
 * algoritmo. Os dois eixos estão em escala logarítmica, com título, unidade
 * e legenda.
 *
 * Um mesmo componente serve para dois usos:
 * - na interface gráfica (é um JPanel);
 * - para gerar PNGs para o artigo (método paraImagem).
 *
 * Os dados vêm do LeitorResultados (resumo.csv). Combinações PULADAS pelo
 * limite de tempo não são desenhadas (sem ponto): ausência de ponto significa
 * "não executado", nunca um valor estimado.
 */
public class PainelGrafico extends JPanel {

    private final Padrao padrao;
    private final Map<String, List<LeitorResultados.Linha>> series = new LinkedHashMap<>();
    private boolean haPulados = false;

    public PainelGrafico(List<LeitorResultados.Linha> linhas, Padrao padrao) {
        this.padrao = padrao;
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(780, 470));

        // Separa as linhas deste padrão, uma série por algoritmo.
        for (LeitorResultados.Linha l : linhas) {
            if (l.padrao != padrao) {
                continue;
            }
            if (l.pulado) {
                haPulados = true;
                continue;
            }
            series.computeIfAbsent(l.algoritmo, k -> new ArrayList<>()).add(l);
        }
        for (List<LeitorResultados.Linha> serie : series.values()) {
            serie.sort(Comparator.comparingInt(l -> l.tamanho));
        }
    }

    /** Gera uma imagem do gráfico (para salvar como PNG). */
    public BufferedImage paraImagem(int largura, int altura) {
        setSize(largura, altura);
        BufferedImage imagem = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = imagem.createGraphics();
        paint(g2);
        g2.dispose();
        return imagem;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Margens e área do gráfico.
        int esq = 85, dir = 165, topo = 45, base = 70;
        int w = getWidth() - esq - dir;
        int h = getHeight() - topo - base;

        // Título, centralizado sobre a área do gráfico.
        g2.setFont(getFont().deriveFont(Font.BOLD, 15f));
        g2.setColor(Color.BLACK);
        String titulo = tituloDoPadrao();
        int larguraTitulo = g2.getFontMetrics().stringWidth(titulo);
        g2.drawString(titulo, esq + (w - larguraTitulo) / 2, 28);

        if (series.isEmpty()) {
            g2.setFont(getFont().deriveFont(13f));
            g2.drawString("Sem dados para este padrão.", esq, topo + 30);
            g2.dispose();
            return;
        }

        // Limites dos dois eixos, em potências de 10 (escala log).
        double xMin = Double.MAX_VALUE, xMax = 0, yMin = Double.MAX_VALUE, yMax = -Double.MAX_VALUE;
        for (List<LeitorResultados.Linha> serie : series.values()) {
            for (LeitorResultados.Linha l : serie) {
                double lx = Math.log10(l.tamanho);
                double ly = Math.log10(Math.max(l.mediaNs, 1) / 1e6); // ms
                xMin = Math.min(xMin, lx);
                xMax = Math.max(xMax, lx);
                yMin = Math.min(yMin, ly);
                yMax = Math.max(yMax, ly);
            }
        }
        double xi = Math.floor(xMin), xf = Math.ceil(xMax);
        double yi = Math.floor(yMin), yf = Math.ceil(yMax);
        if (xf == xi) {
            xf = xi + 1;
        }
        if (yf == yi) {
            yf = yi + 1;
        }

        // Grade, marcas e números do eixo X (potências de 10).
        g2.setFont(getFont().deriveFont(12f));
        FontMetrics fm = g2.getFontMetrics();
        for (int e = (int) xi; e <= (int) xf; e++) {
            int px = esq + (int) Math.round((e - xi) / (xf - xi) * w);
            g2.setColor(new Color(225, 225, 225));
            g2.drawLine(px, topo, px, topo + h);
            g2.setColor(Color.BLACK);
            String rotulo = rotuloPotencia(e);
            g2.drawString(rotulo, px - fm.stringWidth(rotulo) / 2, topo + h + 18);
        }

        // Grade, marcas e números do eixo Y.
        for (int e = (int) yi; e <= (int) yf; e++) {
            int py = topo + h - (int) Math.round((e - yi) / (yf - yi) * h);
            g2.setColor(new Color(225, 225, 225));
            g2.drawLine(esq, py, esq + w, py);
            g2.setColor(Color.BLACK);
            String rotulo = rotuloPotencia(e);
            g2.drawString(rotulo, esq - 8 - fm.stringWidth(rotulo), py + 4);
        }

        // Moldura da área do gráfico.
        g2.setColor(Color.BLACK);
        g2.setStroke(new BasicStroke(1f));
        g2.drawRect(esq, topo, w, h);

        // Linhas e marcadores de cada algoritmo.
        for (Map.Entry<String, List<LeitorResultados.Linha>> e : series.entrySet()) {
            String nome = e.getKey();
            g2.setColor(corDe(nome));
            g2.setStroke(new BasicStroke(2f));

            int xAnt = 0, yAnt = 0;
            boolean primeiro = true;
            for (LeitorResultados.Linha l : e.getValue()) {
                double lx = Math.log10(l.tamanho);
                double ly = Math.log10(Math.max(l.mediaNs, 1) / 1e6);
                int px = esq + (int) Math.round((lx - xi) / (xf - xi) * w);
                int py = topo + h - (int) Math.round((ly - yi) / (yf - yi) * h);
                if (!primeiro) {
                    g2.drawLine(xAnt, yAnt, px, py);
                }
                xAnt = px;
                yAnt = py;
                primeiro = false;
            }
            for (LeitorResultados.Linha l : e.getValue()) {
                double lx = Math.log10(l.tamanho);
                double ly = Math.log10(Math.max(l.mediaNs, 1) / 1e6);
                int px = esq + (int) Math.round((lx - xi) / (xf - xi) * w);
                int py = topo + h - (int) Math.round((ly - yi) / (yf - yi) * h);
                desenharMarcador(g2, nome, px, py);
            }
        }

        // Legenda, à direita da área do gráfico.
        g2.setFont(getFont().deriveFont(13f));
        int ly = topo + 14;
        for (String nome : series.keySet()) {
            g2.setColor(corDe(nome));
            g2.setStroke(new BasicStroke(2f));
            g2.drawLine(esq + w + 18, ly, esq + w + 40, ly);
            desenharMarcador(g2, nome, esq + w + 29, ly);
            g2.setColor(Color.BLACK);
            g2.drawString(nome, esq + w + 48, ly + 5);
            ly += 24;
        }

        // Títulos dos eixos, com a unidade.
        g2.setColor(Color.BLACK);
        g2.setFont(getFont().deriveFont(13f));
        String tituloX = "Tamanho da entrada (número de registros, escala log)";
        g2.drawString(tituloX, esq + (w - g2.getFontMetrics().stringWidth(tituloX)) / 2,
                topo + h + 42);

        String tituloY = "Tempo médio de execução (ms, escala log)";
        AffineTransform original = g2.getTransform();
        g2.translate(20, topo + h / 2);
        g2.rotate(-Math.PI / 2);
        g2.drawString(tituloY, -g2.getFontMetrics().stringWidth(tituloY) / 2, 0);
        g2.setTransform(original);

        // Aviso quando há combinações não executadas.
        if (haPulados) {
            g2.setFont(getFont().deriveFont(Font.ITALIC, 12f));
            g2.setColor(new Color(90, 90, 90));
            g2.drawString("Ausência de ponto = combinação não executada (limite de tempo).",
                    esq, getHeight() - 10);
        }
        g2.dispose();
    }

    /** Cor fixa por algoritmo (igual em todos os gráficos). */
    private static Color corDe(String algoritmo) {
        switch (algoritmo) {
            case "QuickSort":
                return new Color(0x1f77b4);
            case "MergeSort":
                return new Color(0x2ca02c);
            case "BubbleSort":
                return new Color(0xd62728);
            case "SelectionSort":
                return new Color(0xff7f0e);
            default:
                return Color.GRAY;
        }
    }

    /** Marcador fixo por algoritmo, para não depender só da cor. */
    private static void desenharMarcador(Graphics2D g2, String algoritmo, int x, int y) {
        int r = 5;
        g2.setColor(corDe(algoritmo));
        switch (algoritmo) {
            case "QuickSort":
                g2.fillOval(x - r, y - r, 2 * r, 2 * r);
                break;
            case "MergeSort":
                g2.fillRect(x - r, y - r, 2 * r, 2 * r);
                break;
            case "BubbleSort":
                g2.fill(new Polygon(new int[] { x - r - 1, x + r + 1, x },
                        new int[] { y + r, y + r, y - r - 1 }, 3));
                break;
            case "SelectionSort":
                g2.fill(new Polygon(new int[] { x, x + r + 1, x, x - r - 1 },
                        new int[] { y - r - 1, y, y + r + 1, y }, 4));
                break;
            default:
                g2.fillOval(x - r, y - r, 2 * r, 2 * r);
        }
    }

    /** Escreve 10^e como número comum: 0,001; 1; 1.000; 1.000.000... */
    private static String rotuloPotencia(int e) {
        if (e >= 0) {
            return NumberFormat.getIntegerInstance(Locale.forLanguageTag("pt-BR"))
                    .format(Math.round(Math.pow(10, e)));
        }
        return BigDecimal.ONE.scaleByPowerOfTen(e).toPlainString().replace('.', ',');
    }

    private String tituloDoPadrao() {
        return switch (padrao) {
            case ALEATORIO -> "Tempo de ordenação: dados aleatórios";
            case ORDENADO -> "Tempo de ordenação: dados já ordenados";
            case REVERSO -> "Tempo de ordenação: dados em ordem reversa";
        };
    }
}