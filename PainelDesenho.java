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

public class PainelDesenho extends JPanel implements MouseListener, MouseMotionListener {

    private JLabel msg;
    private TipoPrimitivo tipo = TipoPrimitivo.NENHUM;
    private boolean comViewport;
    private Color corAtual = Color.BLACK;
    private int espessura = 1;
    private int x1, y1, x2, y2, x3, y3;
    private int cliques = 0;
    private boolean modoTranslacao = false;
    private Object formaSelecionada = null;
    private int offsetX = 0;
    private int offsetY = 0;
    private List<Object> formas = new ArrayList<>();
    private List<Object> desfeitas = new ArrayList<>();
    private RetaGr retaElastica = null;
    private TrianguloGraf trianguloElastico = null;
    private RetanguloGraf retanguloElastico = null;
    private CirculoGr circuloElastico = null;
    private boolean desenhandoCirculo = false;
    private boolean desenhandoTriangulo = false;
    private int estadoTriangulo = 0;

    public PainelDesenho(JLabel msg, TipoPrimitivo tipo, Color corAtual, int esp) {
        setTipo(tipo);
        setMsg(msg);
        setCorAtual(corAtual);
        setEsp(esp);
        this.addMouseListener(this);
        this.addMouseMotionListener(this);
    }

    public void setTipo(TipoPrimitivo tipo) { this.tipo = tipo; this.cliques = 0; }
    public TipoPrimitivo getTipo() { return this.tipo; }
    public void setEsp(int esp) { this.espessura = esp; }
    public int getEsp() { return this.espessura; }
    public void setCorAtual(Color corAtual) { this.corAtual = corAtual; }
    public Color getCorAtual() { return this.corAtual; }
    public void setMsg(JLabel msg) { this.msg = msg; }
    public JLabel getMsg() { return this.msg; }
    public boolean isComViewport() { return comViewport; }
    public void setComViewport(boolean comViewport) { this.comViewport = comViewport; }

    @Override
    public void mousePressed(MouseEvent e) {
        if (modoTranslacao) {
            formaSelecionada = selecionarFormaEm(e.getX(), e.getY());
            if (formaSelecionada != null) {
                offsetX = e.getX();
                offsetY = e.getY();
            }
            repaint();
            return;
        }
        if (tipo == TipoPrimitivo.PONTO) {
            formas.add(new PontoGr(e.getX(), e.getY(), getCorAtual(), getEsp()));
            desfeitas.clear();
        } else if (tipo == TipoPrimitivo.RETA_EQ || tipo == TipoPrimitivo.RETA_MP || tipo == TipoPrimitivo.RETA_LIB) {
            x1 = e.getX(); y1 = e.getY();
            x2 = x1; y2 = y1;
            retaElastica = new RetaGr(x1, y1, x2, y2, corAtual, "", espessura);
        } else if (tipo == TipoPrimitivo.RETANGULO) {
            x1 = e.getX(); y1 = e.getY();
            retanguloElastico = new RetanguloGraf(new Ponto(x1, y1), new Ponto(x1, y1), getCorAtual(), getEsp());
        } else if (tipo == TipoPrimitivo.CIRCULO_EQ || tipo == TipoPrimitivo.CIRCULO_MP || tipo == TipoPrimitivo.CIRCULO_LIB) {
            x1 = e.getX(); y1 = e.getY();
            circuloElastico = new CirculoGr(x1, y1, 0, getCorAtual(), "", getEsp());
            desenhandoCirculo = true;
        } else if (tipo == TipoPrimitivo.TRIANGULO) {
            if (estadoTriangulo == 0) {
                x1 = e.getX(); y1 = e.getY();
                trianguloElastico = new TrianguloGraf(new Ponto(x1, y1), new Ponto(x1, y1), new Ponto(x1, y1), getCorAtual(), getEsp());
                desenhandoTriangulo = true;
                estadoTriangulo = 1;
            } else if (estadoTriangulo == 2) {
                x3 = e.getX(); y3 = e.getY();
            }
        }
        repaint();
    }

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
        if ((tipo == TipoPrimitivo.RETA_EQ || tipo == TipoPrimitivo.RETA_MP || tipo == TipoPrimitivo.RETA_LIB) && retaElastica != null) {
            retaElastica.atualizarPontoFinal(e.getX(), e.getY());
            repaint();
        } else if (tipo == TipoPrimitivo.TRIANGULO && trianguloElastico != null && desenhandoTriangulo) {
            if (estadoTriangulo == 1) {
                trianguloElastico.atualizarP2(e.getX(), e.getY());
                trianguloElastico.atualizarP3(e.getX(), e.getY());
            } else if (estadoTriangulo == 2) {
                trianguloElastico.atualizarP3(e.getX(), e.getY());
            }
            repaint();
        } else if (tipo == TipoPrimitivo.RETANGULO && retanguloElastico != null) {
            retanguloElastico.atualizarP2(e.getX(), e.getY());
            repaint();
        } else if ((tipo == TipoPrimitivo.CIRCULO_EQ || tipo == TipoPrimitivo.CIRCULO_MP || tipo == TipoPrimitivo.CIRCULO_LIB) && circuloElastico != null && desenhandoCirculo) {
            circuloElastico.atualizarRaio(e.getX(), e.getY());
            repaint();
        }
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        // CORREÇÃO APLICADA AQUI: A seleção não é mais limpa ao soltar o mouse.
        if (modoTranslacao) {
            return; 
        }
        if ((tipo == TipoPrimitivo.RETA_EQ || tipo == TipoPrimitivo.RETA_MP || tipo == TipoPrimitivo.RETA_LIB) && retaElastica != null) {
            retaElastica.atualizarPontoFinal(e.getX(), e.getY());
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
        } else if (tipo == TipoPrimitivo.CIRCULO_EQ || tipo == TipoPrimitivo.CIRCULO_MP || tipo == TipoPrimitivo.CIRCULO_LIB) {
            if (desenhandoCirculo && circuloElastico != null) {
                circuloElastico.atualizarRaio(e.getX(), e.getY());
                formas.add(circuloElastico);
                circuloElastico = null;
                desenhandoCirculo = false;
                desfeitas.clear();
                repaint();
            }
        } else if (tipo == TipoPrimitivo.TRIANGULO && trianguloElastico != null && desenhandoTriangulo) {
            if (estadoTriangulo == 1) {
                trianguloElastico.atualizarP2(e.getX(), e.getY());
                trianguloElastico.atualizarP3(e.getX(), e.getY());
                estadoTriangulo = 2;
                repaint();
            } else if (estadoTriangulo == 2) {
                trianguloElastico.atualizarP3(e.getX(), e.getY());
                formas.add(trianguloElastico);
                trianguloElastico = null;
                desenhandoTriangulo = false;
                estadoTriangulo = 0;
                desfeitas.clear();
                repaint();
            }
        }
    }

    public void setModoTranslacao(boolean ativo) {
        this.modoTranslacao = ativo;
        if (!ativo) formaSelecionada = null;
        repaint();
    }

    private Object selecionarFormaEm(int x, int y) {
        for (int i = formas.size() - 1; i >= 0; --i) {
            Object forma = formas.get(i);
            if (forma instanceof PontoGr p) {
                if (Math.hypot(p.getX() - x, p.getY() - y) <= Math.max(5, p.getDiametro())) return forma;
            } else if (forma instanceof CirculoGr c) {
                if (Math.hypot(c.getCentro().getX() - x, c.getCentro().getY() - y) <= c.getRaio()) return forma;
            } else if (forma instanceof RetaGr r) {
                double x1_reta = r.getP1().getX(), y1_reta = r.getP1().getY();
                double x2_reta = r.getP2().getX(), y2_reta = r.getP2().getY();
                double dx = x2_reta - x1_reta, dy = y2_reta - y1_reta;
                double t = 0, denom = dx * dx + dy * dy;
                if (denom != 0) t = ((x - x1_reta) * dx + (y - y1_reta) * dy) / denom;
                t = Math.max(0, Math.min(1, t));
                double projx = x1_reta + t * dx, projy = y1_reta + t * dy;
                if (Math.hypot(projx - x, projy - y) <= Math.max(5, r.getEspReta())) return forma;
            } else if (forma instanceof RetanguloGraf rg) {
                double minX = Math.min(rg.getP1().getX(), rg.getP2().getX());
                double maxX = Math.max(rg.getP1().getX(), rg.getP2().getX());
                double minY = Math.min(rg.getP1().getY(), rg.getP2().getY());
                double maxY = Math.max(rg.getP1().getY(), rg.getP2().getY());
                if (x >= minX && x <= maxX && y >= minY && y <= maxY) return forma;
            } else if (forma instanceof TrianguloGraf tg) {
                double minX = Math.min(Math.min(tg.getP1().getX(), tg.getP2().getX()), tg.getP3().getX());
                double maxX = Math.max(Math.max(tg.getP1().getX(), tg.getP2().getX()), tg.getP3().getX());
                double minY = Math.min(Math.min(tg.getP1().getY(), tg.getP2().getY()), tg.getP3().getY());
                double maxY = Math.max(Math.max(tg.getP1().getY(), tg.getP2().getY()), tg.getP3().getY());
                if (x >= minX && x <= maxX && y >= minY && y <= maxY) return forma;
            }
        }
        return null;
    }

    private void aplicarTranslacaoSelecionada(int dx, int dy) {
        if (formaSelecionada == null) return;
        if (formaSelecionada instanceof PontoGr) { ((PontoGr) formaSelecionada).translacao(dx, dy);
        } else if (formaSelecionada instanceof CirculoGr) { ((CirculoGr) formaSelecionada).translacao(dx, dy);
        } else if (formaSelecionada instanceof RetaGr) { ((RetaGr) formaSelecionada).translacao(dx, dy);
        } else if (formaSelecionada instanceof TrianguloGraf) { ((TrianguloGraf) formaSelecionada).translacao(dx, dy);
        } else if (formaSelecionada instanceof RetanguloGraf) { ((RetanguloGraf) formaSelecionada).translacao(dx, dy);
        }
    }

    @Override
    public void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        desenharPrimitivos(g2d);
        if (formaSelecionada != null) {
            desenharSelecao(g2d, formaSelecionada);
        }
        if (retaElastica != null) retaElastica.desenharRetaLib(g2d);
        if (retanguloElastico != null) retanguloElastico.desenharRetangulo(g2d);
        if (trianguloElastico != null) trianguloElastico.desenharTriangulo(g2d);
        if (circuloElastico != null && desenhandoCirculo) circuloElastico.desenharCirculoLib(g2d);
    }

    public void desenharPrimitivos(Graphics2D g) {
        for (Object forma : formas) {
            if (forma instanceof PontoGr) ((PontoGr) forma).desenharPonto(g);
            else if (forma instanceof RetaGr) ((RetaGr) forma).desenharRetaLib(g);
            else if (forma instanceof CirculoGr) ((CirculoGr) forma).desenharCirculoLib(g);
            else if (forma instanceof RetanguloGraf) ((RetanguloGraf) forma).desenharRetangulo(g);
            else if (forma instanceof TrianguloGraf) ((TrianguloGraf) forma).desenharTriangulo(g);
        }
    }

    private void desenharSelecao(Graphics2D g2d, Object forma) {
        Stroke oldStroke = g2d.getStroke();
        Color oldColor = g2d.getColor();
        g2d.setColor(Color.RED);
        g2d.setStroke(new BasicStroke(2.0f));
        final int handleSize = 6, half = handleSize / 2;
        try {
            if (forma instanceof PontoGr p) {
                int cx = (int) Math.round(p.getX()); int cy = (int) Math.round(p.getY());
                g2d.drawRect(cx - half - 2, cy - half - 2, handleSize + 4, handleSize + 4);
                g2d.fillRect(cx - half, cy - half, handleSize, handleSize);
            } else if (forma instanceof CirculoGr c) {
                int cx = (int) Math.round(c.getCentro().getX()); int cy = (int) Math.round(c.getCentro().getY());
                int r = (int) Math.round(c.getRaio());
                g2d.drawOval(cx - r - 3, cy - r - 3, 2 * r + 6, 2 * r + 6);
                g2d.fillRect(cx - half, cy - r - 3 - half, handleSize, handleSize);
            } else if (forma instanceof RetaGr r) {
                int x1_r = (int) Math.round(r.getP1().getX()); int y1_r = (int) Math.round(r.getP1().getY());
                int x2_r = (int) Math.round(r.getP2().getX()); int y2_r = (int) Math.round(r.getP2().getY());
                g2d.drawLine(x1_r, y1_r, x2_r, y2_r);
                g2d.fillRect(x1_r - half, y1_r - half, handleSize, handleSize);
                g2d.fillRect(x2_r - half, y2_r - half, handleSize, handleSize);
            } else if (forma instanceof RetanguloGraf rg) {
                int minX = (int) Math.round(Math.min(rg.getP1().getX(), rg.getP2().getX()));
                int minY = (int) Math.round(Math.min(rg.getP1().getY(), rg.getP2().getY()));
                int w = (int) Math.round(Math.abs(rg.getP2().getX() - rg.getP1().getX()));
                int h = (int) Math.round(Math.abs(rg.getP2().getY() - rg.getP1().getY()));
                g2d.drawRect(minX - 3, minY - 3, w + 6, h + 6);
                g2d.fillRect(minX - half, minY - half, handleSize, handleSize);
                g2d.fillRect(minX + w - half, minY - half, handleSize, handleSize);
                g2d.fillRect(minX - half, minY + h - half, handleSize, handleSize);
                g2d.fillRect(minX + w - half, minY + h - half, handleSize, handleSize);
            } else if (forma instanceof TrianguloGraf tg) {
                int p1x = (int) Math.round(tg.getP1().getX()); int p1y = (int) Math.round(tg.getP1().getY());
                int p2x = (int) Math.round(tg.getP2().getX()); int p2y = (int) Math.round(tg.getP2().getY());
                int p3x = (int) Math.round(tg.getP3().getX()); int p3y = (int) Math.round(tg.getP3().getY());
                int[] xs = {p1x, p2x, p3x}; int[] ys = {p1y, p2y, p3y};
                g2d.drawPolygon(xs, ys, 3);
                g2d.fillRect(p1x - half, p1y - half, handleSize, handleSize);
                g2d.fillRect(p2x - half, p2y - half, handleSize, handleSize);
                g2d.fillRect(p3x - half, p3y - half, handleSize, handleSize);
            }
        } finally {
            g2d.setStroke(oldStroke);
            g2d.setColor(oldColor);
        }
    }

    public void limparTela() { formas.clear(); desfeitas.clear(); x1=y1=x2=y2=x3=y3=0; cliques=0; repaint(); }
    public void desfazer() { if (!formas.isEmpty()) { desfeitas.add(formas.remove(formas.size() - 1)); repaint(); } }
    public void refazer() { if (!desfeitas.isEmpty()) { formas.add(desfeitas.remove(desfeitas.size() - 1)); repaint(); } }
    public Object getFormaSelecionada() { return this.formaSelecionada; }
    public void transladarSelecionado(double dx, double dy) { if (formaSelecionada != null) { aplicarTranslacaoSelecionada((int)dx, (int)dy); repaint(); } }
    
    public void escalarSelecionado(double sx, double sy, double px, double py) {
        if (formaSelecionada == null) return;
        if (formaSelecionada instanceof CirculoGr c) {
            double novoRaio = c.getRaio() * sx;
            c.setRaio((int)Math.round(novoRaio));
            Ponto centro = c.getCentro();
            centro.setX(px + (centro.getX() - px) * sx);
            centro.setY(py + (centro.getY() - py) * sy);
            repaint();
            return;
        }
        double[][] T1 = {{1,0,-px},{0,1,-py},{0,0,1}};
        double[][] S = {{sx,0,0},{0,sy,0},{0,0,1}};
        double[][] T2 = {{1,0,px},{0,1,py},{0,0,1}};
        aplicarTransformacaoSelecionada(multiplicaMatrizes(T2, multiplicaMatrizes(S, T1)));
    }

    public void rotacionarSelecionado(double anguloGraus, double px, double py) {
        if (formaSelecionada == null) return;
        double rad = Math.toRadians(anguloGraus);
        double cos = Math.cos(rad), sin = Math.sin(rad);
        double[][] T1 = {{1,0,-px},{0,1,-py},{0,0,1}};
        double[][] R = {{cos,-sin,0},{sin,cos,0},{0,0,1}};
        double[][] T2 = {{1,0,px},{0,1,py},{0,0,1}};
        aplicarTransformacaoSelecionada(multiplicaMatrizes(T2, multiplicaMatrizes(R, T1)));
    }

    private void aplicarTransformacaoSelecionada(double[][] m) {
        if (formaSelecionada == null) return;
        if (formaSelecionada instanceof PontoGr) { ((PontoGr) formaSelecionada).aplicarTransformacao(m);
        } else if (formaSelecionada instanceof CirculoGr) { ((CirculoGr) formaSelecionada).getCentro().aplicarTransformacao(m);
        } else if (formaSelecionada instanceof RetaGr) { ((RetaGr) formaSelecionada).aplicarTransformacao(m);
        } else if (formaSelecionada instanceof TrianguloGraf) { ((TrianguloGraf) formaSelecionada).aplicarTransformacao(m);
        } else if (formaSelecionada instanceof RetanguloGraf) { ((RetanguloGraf) formaSelecionada).aplicarTransformacao(m);
        }
        repaint();
    }

    private static double[][] multiplicaMatrizes(double[][] a, double[][] b) {
        double[][] res = new double[3][3];
        for (int i=0; i<3; i++) for (int j=0; j<3; j++) for (int k=0; k<3; k++) res[i][j] += a[i][k] * b[k][j];
        return res;
    }
    
    public void salvar(File arquivo) throws IOException { jsonCoisas.salvarFormasGraficas(formas, arquivo); }
    public void carregar(File arquivo) throws IOException { limparTela(); formas = jsonCoisas.carregarFormasGraficas(arquivo); repaint(); }
    @Override public void mouseClicked(MouseEvent e) {}
    @Override public void mouseEntered(MouseEvent e) {}
    @Override public void mouseExited(MouseEvent e) {}
    @Override public void mouseMoved(MouseEvent e) { this.msg.setText("(" + e.getX() + ", " + e.getY() + ") - " + getTipo()); }
}