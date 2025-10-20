import circulo.CirculoGr;
import constantes.TipoPrimitivo;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.BasicStroke;
import java.awt.Stroke;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JPanel;
import ponto.Ponto;
import ponto.PontoGr;
import reta.RetaGr;
import retangulo.RetanguloGraf;
import triangulo.TrianguloGraf;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;

/**
 * Painel responsavel pelo desenho de primitivos graficos.
 * Gerencia a interacao com o usuario atraves de eventos de mouse e renderiza
 * as formas geometricas na tela. Suporta funcoes de desfazer, refazer e
 * persistencia em formato JSON.
 * 
 * @author Amora Marinho Machado
 * @author Gabriel Azevedo Cruz
 * @author Gabriel Mechi Lima
 * @author Luiz Fernando de Marchi Andrade
 * @version 05/09/2025
 */
public class PainelDesenho extends JPanel implements MouseListener, MouseMotionListener {

    // --- Vari�veis da UI e de Estado ---

    /** Label para exibir mensagens ao usuario */
    private JLabel msg;

    /** Tipo de primitivo atualmente selecionado */
    private TipoPrimitivo tipo = TipoPrimitivo.NENHUM;

    /** Indica se o viewport esta ativo */
    private boolean comViewport;

    /** Cor atual para desenho */
    private Color corAtual = Color.BLACK;

    /** Espessura atual do tra�o */
    private int espessura = 1;

    // --- Coordenadas tempor�rias para desenho ---

    /** Coordenada X do primeiro ponto */
    private int x1;

    /** Coordenada Y do primeiro ponto */
    private int y1;

    /** Coordenada X do segundo ponto */
    private int x2;

    /** Coordenada Y do segundo ponto */
    private int y2;

    /** Coordenada X do terceiro ponto */
    private int x3;

    /** Coordenada Y do terceiro ponto */
    private int y3;

    /** Contador de cliques do mouse */
    private int cliques = 0;

    // --- Estado para translacao/arrastar ---
    /** Quando true, o painel entra em modo de translacao de formas */
    private boolean modoTranslacao = false;

    /** Forma atual selecionada para translacao (null se nenhuma) */
    private Object formaSelecionada = null;

    /** Offset do mouse em relacao ao inicio da translacao (para arrastar) */
    private int offsetX = 0;
    private int offsetY = 0;

    // --- Estruturas de Dados para Formas e Hist�rico ---

    /** Lista de formas desenhadas na tela */
    private List<Object> formas = new ArrayList<>();

    /** Lista de formas desfeitas (para funcao refazer) */
    private List<Object> desfeitas = new ArrayList<>();

    /** Reta temporaria durante o desenho (feedback visual) */
    private RetaGr retaElastica = null;

    /** Triangulo temporario durante o desenho (feedback visual) */
    private TrianguloGraf trianguloElastico = null;

    /** Retangulo temporario durante o desenho (feedback visual) */
    private RetanguloGraf retanguloElastico = null;

    /** Circulo temporario durante o desenho (feedback visual) */
    private CirculoGr circuloElastico = null;

    /** Indica se esta desenhando um circulo */
    private boolean desenhandoCirculo = false;

    /** Indica se esta desenhando um triangulo */
    private boolean desenhandoTriangulo = false;

    /** Estado do desenho do triangulo: 0=aguardando p1, 1=aguardando p2, 2=aguardando p3 */
    private int estadoTriangulo = 0;

    /**
     * Construtor do painel de desenho.
     * 
     * @param msg label para exibir mensagens
     * @param tipo tipo inicial de primitivo
     * @param corAtual cor inicial de desenho
     * @param esp espessura inicial do tra�o
     */
    public PainelDesenho(JLabel msg, TipoPrimitivo tipo, Color corAtual, int esp) {
        setTipo(tipo);
        setMsg(msg);
        setCorAtual(corAtual);
        setEsp(esp);

        this.addMouseListener(this);
        this.addMouseMotionListener(this);
    }

    // --- Getters e Setters ---

    /**
     * Define o tipo de primitivo a ser desenhado.
     * 
     * @param tipo tipo de primitivo
     */
    public void setTipo(TipoPrimitivo tipo) {
        this.tipo = tipo;
        this.cliques = 0;
    }

    /**
     * Retorna o tipo de primitivo atual.
     * 
     * @return tipo de primitivo
     */
    public TipoPrimitivo getTipo(){ return this.tipo; }

    /**
     * Define a espessura do tra�o.
     * 
     * @param esp espessura em pixels
     */
    public void setEsp(int esp){ this.espessura = esp; }

    /**
     * Retorna a espessura atual do tra�o.
     * 
     * @return espessura em pixels
     */
    public int getEsp(){ return this.espessura; }

    /**
     * Define a cor atual de desenho.
     * 
     * @param corAtual cor para desenho
     */
    public void setCorAtual(Color corAtual){ this.corAtual = corAtual; }

    /**
     * Retorna a cor atual de desenho.
     * 
     * @return cor atual
     */
    public Color getCorAtual(){ return this.corAtual; }

    /**
     * Define o label de mensagens.
     * 
     * @param msg label para exibir mensagens
     */
    public void setMsg(JLabel msg){ this.msg = msg; }

    /**
     * Retorna o label de mensagens.
     * 
     * @return label de mensagens
     */
    public JLabel getMsg(){ return this.msg; }

    /**
     * Verifica se o viewport esta ativo.
     * 
     * @return true se viewport esta ativo, false caso contrario
     */
    public boolean isComViewport() { return comViewport; }

    /**
     * Define se o viewport esta ativo.
     * 
     * @param comViewport true para ativar viewport, false para desativar
     */
    public void setComViewport(boolean comViewport) { this.comViewport = comViewport; }

    // --- L�gica de Desenho e Eventos de Mouse ---

    /**
     * Tratador de evento de pressionar botao do mouse.
     * Inicia o processo de desenho de primitivos baseado no tipo selecionado.
     * 
     * @param e evento do mouse
     */
    @Override
    public void mousePressed(MouseEvent e) {
        // Se estivermos no modo translacao, tentamos selecionar uma forma
        if (modoTranslacao) {
            formaSelecionada = selecionarFormaEm(e.getX(), e.getY());
            if (formaSelecionada != null) {
                // calcula offset entre o ponto do mouse e a posicao da forma
                offsetX = e.getX();
                offsetY = e.getY();
            }
            return;
        }
        if (tipo == TipoPrimitivo.PONTO) {
            formas.add(new PontoGr(e.getX(), e.getY(), getCorAtual(), getEsp()));
            desfeitas.clear();

        } else if (tipo == TipoPrimitivo.RETA_EQ ||
        tipo == TipoPrimitivo.RETA_MP ||
        tipo == TipoPrimitivo.RETA_LIB) {
            x1 = e.getX();
            y1 = e.getY();
            x2 = x1;
            y2 = y1;
            retaElastica = new RetaGr(x1, y1, x2, y2, corAtual, espessura);

        } else if (tipo == TipoPrimitivo.RETANGULO) {
            x1 = e.getX();
            y1 = e.getY();
            retanguloElastico = new RetanguloGraf(new Ponto(x1, y1), new Ponto(x1, y1), getCorAtual(), getEsp());

        } else if (tipo == TipoPrimitivo.CIRCULO_EQ ||
        tipo == TipoPrimitivo.CIRCULO_MP ||
        tipo == TipoPrimitivo.CIRCULO_LIB) {
            x1 = e.getX();
            y1 = e.getY();
            circuloElastico = new CirculoGr(x1, y1, 0, getCorAtual(), "", getEsp());
            desenhandoCirculo = true;

        } else if (tipo == TipoPrimitivo.TRIANGULO) {
            if (estadoTriangulo == 0) {
                // Primeira etapa: iniciar o triangulo
                x1 = e.getX();
                y1 = e.getY();
                trianguloElastico = new TrianguloGraf(
                    new Ponto(x1, y1),
                    new Ponto(x1, y1),
                    new Ponto(x1, y1),
                    getCorAtual(),
                    getEsp()
                );
                desenhandoTriangulo = true;
                estadoTriangulo = 1;

            } else if (estadoTriangulo == 2) {
                // Terceira etapa: iniciar movimento do terceiro ponto
                // (mousePressed ap�s soltar o segundo ponto)
                x3 = e.getX();
                y3 = e.getY();
            }
        }
        repaint();
    }

    /**
     * Tratador de evento de arrastar o mouse.
     * Atualiza as formas elasticas durante o desenho para fornecer feedback visual.
     * 
     * @param e evento do mouse
     */
    @Override
    public void mouseDragged(MouseEvent e) {
        if (modoTranslacao && formaSelecionada != null) {
            int dx = e.getX() - offsetX;
            int dy = e.getY() - offsetY;
            aplicarTranslacaoSelecionada(dx, dy);
            offsetX = e.getX();
            offsetY = e.getY();
            repaint();
            return;
        }
        if ((tipo == TipoPrimitivo.RETA_EQ ||
            tipo == TipoPrimitivo.RETA_MP ||
            tipo == TipoPrimitivo.RETA_LIB) && retaElastica != null) {
            x2 = e.getX();
            y2 = e.getY();
            retaElastica.atualizarPontoFinal(x2, y2);
            repaint();

        } else if (tipo == TipoPrimitivo.TRIANGULO && trianguloElastico != null && desenhandoTriangulo) {
            if (estadoTriangulo == 1) {
                // Primeira etapa: arrastar p2 (base do triangulo)
                trianguloElastico.atualizarP2(e.getX(), e.getY());
                // p3 segue p2 (triangulo achatado at� soltar)
                trianguloElastico.atualizarP3(e.getX(), e.getY());

            } else if (estadoTriangulo == 2) {
                // Segunda etapa: arrastar p3 (altura do triangulo)
                trianguloElastico.atualizarP3(e.getX(), e.getY());
            }
            repaint();

        } else if (tipo == TipoPrimitivo.RETANGULO && retanguloElastico != null) {
            retanguloElastico.atualizarP2(e.getX(), e.getY());
            repaint();

        } else if ((tipo == TipoPrimitivo.CIRCULO_EQ ||
            tipo == TipoPrimitivo.CIRCULO_MP ||
            tipo == TipoPrimitivo.CIRCULO_LIB) && circuloElastico != null && desenhandoCirculo) {
            circuloElastico.atualizarRaio(e.getX(), e.getY());
            repaint();
        }
    }

    /**
     * Tratador de evento de soltar botao do mouse.
     * Finaliza o desenho da forma e adiciona a lista de formas.
     * 
     * @param e evento do mouse
     */
    @Override
    public void mouseReleased(MouseEvent e) {
        if (modoTranslacao) {
            formaSelecionada = null;
            return;
        }
        if ((tipo == TipoPrimitivo.RETA_EQ ||
            tipo == TipoPrimitivo.RETA_MP ||
            tipo == TipoPrimitivo.RETA_LIB) && retaElastica != null) {
            x2 = e.getX();
            y2 = e.getY();
            retaElastica.atualizarPontoFinal(x2, y2);
            formas.add(retaElastica);
            retaElastica = null;
            desfeitas.clear();
            repaint();

        } else if (tipo == TipoPrimitivo.RETANGULO && retanguloElastico != null) {
            retanguloElastico.atualizarP2(e.getX(), e.getY());
            formas.add(retanguloElastico);
            retanguloElastico = null;
            desfeitas.clear();
            repaint();

        } else if (tipo == TipoPrimitivo.CIRCULO_EQ || 
        tipo == TipoPrimitivo.CIRCULO_MP || 
        tipo == TipoPrimitivo.CIRCULO_LIB) {
            if (desenhandoCirculo && circuloElastico != null) {
                x2 = e.getX();
                y2 = e.getY();
                circuloElastico.atualizarRaio(x2, y2);
                formas.add(circuloElastico);
                circuloElastico = null;
                desenhandoCirculo = false;
                desfeitas.clear();
                repaint();
            }

        } else if (tipo == TipoPrimitivo.TRIANGULO && trianguloElastico != null && desenhandoTriangulo) {
            if (estadoTriangulo == 1) {
                // Finalizou primeira etapa: fixou p2
                x2 = e.getX();
                y2 = e.getY();
                trianguloElastico.atualizarP2(x2, y2);
                trianguloElastico.atualizarP3(x2, y2);
                estadoTriangulo = 2; // Passa para segunda etapa
                repaint();

            } else if (estadoTriangulo == 2) {
                // Finalizou segunda etapa: fixou p3, triangulo completo
                x3 = e.getX();
                y3 = e.getY();
                trianguloElastico.atualizarP3(x3, y3);
                formas.add(trianguloElastico);
                trianguloElastico = null;
                desenhandoTriangulo = false;
                estadoTriangulo = 0; // Reset para pr�ximo triangulo
                desfeitas.clear();
                repaint();
            }
        }
    }

    /**
     * Ativa/desativa o modo translacao. Quando ativo, cliques e arrastes
     * tentarao selecionar e mover formas existentes em vez de criar novas.
     *
     * @param ativo true para ativar modo translacao
     */
    public void setModoTranslacao(boolean ativo) {
        this.modoTranslacao = ativo;
        // limpar selecao anterior
        if (!ativo) formaSelecionada = null;
    }

    /**
     * Tenta selecionar uma forma a partir de coordenadas de clique (x,y).
     * Implementa um hit-test simples por tipo de forma.
     *
     * @param x coordenada x do clique
     * @param y coordenada y do clique
     * @return objeto selecionado ou null se nenhum
     */
    private Object selecionarFormaEm(int x, int y) {
        // percorre formas do topo (fim da lista) para frente
        for (int i = formas.size() - 1; i >= 0; --i) {
            Object forma = formas.get(i);
            if (forma instanceof PontoGr) {
                PontoGr p = (PontoGr) forma;
                double dist = Math.hypot(p.getX() - x, p.getY() - y);
                if (dist <= Math.max(5, p.getDiametro())) return forma;
            } else if (forma instanceof CirculoGr) {
                CirculoGr c = (CirculoGr) forma;
                double dx = c.getCentro().getX() - x;
                double dy = c.getCentro().getY() - y;
                if (Math.hypot(dx, dy) <= c.getRaio()) return forma;
            } else if (forma instanceof RetaGr) {
                RetaGr r = (RetaGr) forma;
                // ponto-segmento distance
                double x1 = r.getP1().getX(), y1 = r.getP1().getY();
                double x2 = r.getP2().getX(), y2 = r.getP2().getY();
                double dx = x2 - x1, dy = y2 - y1;
                double t = 0;
                double denom = dx*dx + dy*dy;
                if (denom != 0) t = ((x - x1)*dx + (y - y1)*dy)/denom;
                t = Math.max(0, Math.min(1, t));
                double projx = x1 + t*dx, projy = y1 + t*dy;
                double dist = Math.hypot(projx - x, projy - y);
                if (dist <= Math.max(5, r.getEspReta())) return forma;
            } else if (forma instanceof RetanguloGraf) {
                RetanguloGraf rg = (RetanguloGraf) forma;
                double minX = Math.min(rg.getP1().getX(), rg.getP2().getX());
                double maxX = Math.max(rg.getP1().getX(), rg.getP2().getX());
                double minY = Math.min(rg.getP1().getY(), rg.getP2().getY());
                double maxY = Math.max(rg.getP1().getY(), rg.getP2().getY());
                if (x >= minX && x <= maxX && y >= minY && y <= maxY) return forma;
            } else if (forma instanceof TrianguloGraf) {
                TrianguloGraf tg = (TrianguloGraf) forma;
                // bounding-box quick test
                double minX = Math.min(Math.min(tg.getP1().getX(), tg.getP2().getX()), tg.getP3().getX());
                double maxX = Math.max(Math.max(tg.getP1().getX(), tg.getP2().getX()), tg.getP3().getX());
                double minY = Math.min(Math.min(tg.getP1().getY(), tg.getP2().getY()), tg.getP3().getY());
                double maxY = Math.max(Math.max(tg.getP1().getY(), tg.getP2().getY()), tg.getP3().getY());
                if (x >= minX && x <= maxX && y >= minY && y <= maxY) return forma;
            }
        }
        return null;
    }

    /**
     * Aplica translacao dx,dy na forma selecionada (delegando aos modelos).
     *
     * @param dx delta x
     * @param dy delta y
     */
    private void aplicarTranslacaoSelecionada(int dx, int dy) {
        if (formaSelecionada == null) return;
        if (formaSelecionada instanceof PontoGr) {
            ((PontoGr) formaSelecionada).translacao(dx, dy);
        } else if (formaSelecionada instanceof CirculoGr) {
            ((CirculoGr) formaSelecionada).translacao(dx, dy);
        } else if (formaSelecionada instanceof RetaGr) {
            ((RetaGr) formaSelecionada).translacao(dx, dy);
        } else if (formaSelecionada instanceof TrianguloGraf) {
            ((TrianguloGraf) formaSelecionada).translacao(dx, dy);
        } else if (formaSelecionada instanceof RetanguloGraf) {
            ((RetanguloGraf) formaSelecionada).translacao(dx, dy);
        }
    }

    /**
     * Renderiza o componente na tela.
     * Desenha todas as formas armazenadas e as formas elasticas temporarias.
     * 
     * @param g contexto grafico
     */
    @Override
    public void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        desenharPrimitivos(g2d);

        // Desenha destaque de selecao se houver forma selecionada
        if (formaSelecionada != null) {
            desenharSelecao(g2d, formaSelecionada);
        }

        if (retaElastica != null) {
            retaElastica.desenharRetaLib(g2d);
        }
        if (retanguloElastico != null) {
            retanguloElastico.desenharRetangulo(g2d);
        }
        if (trianguloElastico != null) {
            trianguloElastico.desenharTriangulo(g2d);
        }
        if (circuloElastico != null && desenhandoCirculo) {
            circuloElastico.desenharCirculoLib(g2d);
        }
    }

    /**
     * Desenha todos os primitivos armazenados na lista de formas.
     * 
     * @param g contexto grafico 2D
     */
    public void desenharPrimitivos(Graphics2D g) {
        for (Object forma : formas) {
            if (forma instanceof PontoGr) {
                ((PontoGr) forma).desenharPonto(g);
            } else if (forma instanceof RetaGr) {
                ((RetaGr) forma).desenharRetaLib(g);
            } else if (forma instanceof CirculoGr) {
                ((CirculoGr) forma).desenharCirculoLib(g);
            } else if (forma instanceof RetanguloGraf) {
                ((RetanguloGraf) forma).desenharRetangulo(g);
            } else if (forma instanceof TrianguloGraf) {
                ((TrianguloGraf) forma).desenharTriangulo(g);
            }
        }
    }

    /**
     * Desenha um contorno e pequenos "handles" na forma selecionada para
     * fornecer feedback visual ao usuario.
     *
     * @param g2d contexto grafico 2D
     * @param forma forma selecionada
     */
    private void desenharSelecao(Graphics2D g2d, Object forma) {
        // salva estado grafico
        Stroke oldStroke = g2d.getStroke();
        java.awt.Color oldColor = g2d.getColor();

        // estilo do destaque
        g2d.setColor(Color.RED);
        g2d.setStroke(new BasicStroke(2.0f));

        final int handleSize = 6;
        final int half = handleSize / 2;

        try {
            if (forma instanceof PontoGr) {
                PontoGr p = (PontoGr) forma;
                int cx = (int) Math.round(p.getX());
                int cy = (int) Math.round(p.getY());


                // desenha um pequeno retangulo ao redor do ponto
                g2d.drawRect(cx - half - 2, cy - half - 2, handleSize + 4, handleSize + 4);
                g2d.fillRect(cx - half, cy - half, handleSize, handleSize);

            } else if (forma instanceof CirculoGr) {
                CirculoGr c = (CirculoGr) forma;
                int cx = (int) Math.round(c.getCentro().getX());
                int cy = (int) Math.round(c.getCentro().getY());
                int r = (int) Math.round(c.getRaio());
                g2d.drawOval(cx - r - 3, cy - r - 3, 2 * r + 6, 2 * r + 6);
                // handle no ponto superior
                g2d.fillRect(cx - half, cy - r - 3 - half, handleSize, handleSize);

            } else if (forma instanceof RetaGr) {
                RetaGr r = (RetaGr) forma;
                int x1 = (int) Math.round(r.getP1().getX());
                int y1 = (int) Math.round(r.getP1().getY());
                int x2 = (int) Math.round(r.getP2().getX());
                int y2 = (int) Math.round(r.getP2().getY());
                // desenha linha em destaque por cima
                g2d.drawLine(x1, y1, x2, y2);
                // handles nas extremidades
                g2d.fillRect(x1 - half, y1 - half, handleSize, handleSize);
                g2d.fillRect(x2 - half, y2 - half, handleSize, handleSize);

            } else if (forma instanceof RetanguloGraf) {
                RetanguloGraf rg = (RetanguloGraf) forma;
                int minX = (int) Math.round(Math.min(rg.getP1().getX(), rg.getP2().getX()));
                int minY = (int) Math.round(Math.min(rg.getP1().getY(), rg.getP2().getY()));
                int w = (int) Math.round(Math.abs(rg.getP2().getX() - rg.getP1().getX()));
                int h = (int) Math.round(Math.abs(rg.getP2().getY() - rg.getP1().getY()));
                g2d.drawRect(minX - 3, minY - 3, w + 6, h + 6);
                // quatro handles
                g2d.fillRect(minX - half, minY - half, handleSize, handleSize);
                g2d.fillRect(minX + w - half, minY - half, handleSize, handleSize);
                g2d.fillRect(minX - half, minY + h - half, handleSize, handleSize);
                g2d.fillRect(minX + w - half, minY + h - half, handleSize, handleSize);

            } else if (forma instanceof TrianguloGraf) {
                TrianguloGraf tg = (TrianguloGraf) forma;
                int x1 = (int) Math.round(tg.getP1().getX());
                int y1 = (int) Math.round(tg.getP1().getY());
                int x2 = (int) Math.round(tg.getP2().getX());
                int y2 = (int) Math.round(tg.getP2().getY());
                int x3 = (int) Math.round(tg.getP3().getX());
                int y3 = (int) Math.round(tg.getP3().getY());
                // polygon outline
                int[] xs = new int[] { x1, x2, x3 };
                int[] ys = new int[] { y1, y2, y3 };
                g2d.drawPolygon(xs, ys, 3);
                // handles nos vertices
                g2d.fillRect(x1 - half, y1 - half, handleSize, handleSize);
                g2d.fillRect(x2 - half, y2 - half, handleSize, handleSize);
                g2d.fillRect(x3 - half, y3 - half, handleSize, handleSize);
            }
        } finally {
            // restaura grafico
            g2d.setStroke(oldStroke);
            g2d.setColor(oldColor);
        }
    }

    // --- M�todos de Controle ---

    /**
     * Limpa toda a tela, removendo todas as formas desenhadas.
     * Reseta tambem o historico de undo/redo e coordenadas temporarias.
     */
    public void limparTela() {
        formas.clear();
        desfeitas.clear();
        x1 = y1 = x2 = y2 = x3 = y3 = 0;
        cliques = 0;
        repaint();
    }

    /**
     * Desfaz a ultima forma desenhada.
     * Move a forma para a lista de desfeitas, permitindo refaze-la.
     */
    public void desfazer() {
        if (!formas.isEmpty()) {
            Object ultimaForma = formas.remove(formas.size() - 1);
            desfeitas.add(ultimaForma);
            repaint();
        }
    }

    /**
     * Refaz a ultima forma desfeita.
     * Move a forma da lista de desfeitas de volta para a lista de formas.
     */
    public void refazer() {
        if (!desfeitas.isEmpty()) {
            Object ultimaFormaDesfeita = desfeitas.remove(desfeitas.size() - 1);
            formas.add(ultimaFormaDesfeita);
            repaint();
        }
    }

    // --- M�todos de Salvar/Carregar em JSON ---

    /**
     * Salva todas as formas desenhadas em um arquivo JSON.
     * Delega a responsabilidade de serializacao para a classe jsonCoisas.
     * 
     * @param arquivo arquivo onde sera salvo o desenho
     * @throws IOException se houver erro ao escrever no arquivo
     */
    public void salvar(File arquivo) throws IOException {
        jsonCoisas.salvarFormasGraficas(formas, arquivo);
    }

    /**
     * Carrega formas de um arquivo JSON.
     * Delega a responsabilidade de desserializacao para a classe jsonCoisas.
     * 
     * @param arquivo arquivo JSON a ser carregado
     * @throws IOException se houver erro ao ler o arquivo
     */
    public void carregar(File arquivo) throws IOException {
        limparTela();
        formas = jsonCoisas.carregarFormasGraficas(arquivo);
        repaint();
    }

    /**
     * Converte um objeto Color para formato JSON.
     * 
     * @param cor cor a ser convertida
     * @return objeto JSON contendo componentes RGB da cor
     */
    private JSONObject corToJson(Color cor) {
        JSONObject json = new JSONObject();
        json.put("r", cor.getRed());
        json.put("g", cor.getGreen());
        json.put("b", cor.getBlue());
        return json;
    }

    /**
     * Converte um objeto JSON para Color.
     * 
     * @param json objeto JSON contendo componentes RGB
     * @return objeto Color correspondente
     */
    private Color jsonToCor(JSONObject json) {
        int r = json.getInt("r");
        int g = json.getInt("g");
        int b = json.getInt("b");
        return new Color(r, g, b);
    }

    // --- Listeners de Mouse n�o utilizados ---

    /**
     * Tratador de clique do mouse (nao utilizado).
     * 
     * @param e evento do mouse
     */
    @Override public void mouseClicked(MouseEvent e) {}

    /**
     * Tratador de entrada do mouse na area (nao utilizado).
     * 
     * @param e evento do mouse
     */
    @Override public void mouseEntered(MouseEvent e) {}

    /**
     * Tratador de saida do mouse da area (nao utilizado).
     * 
     * @param e evento do mouse
     */
    @Override public void mouseExited(MouseEvent e) {}

    /**
     * Tratador de movimento do mouse.
     * Atualiza a mensagem exibindo as coordenadas atuais e o tipo de primitivo.
     * 
     * @param e evento do mouse
     */
    @Override public void mouseMoved(MouseEvent e) {
        this.msg.setText("(" + e.getX() + ", " + e.getY() + ") - " + getTipo());
    }
}