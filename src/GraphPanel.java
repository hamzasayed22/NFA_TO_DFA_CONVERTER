import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.util.Collections;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javax.swing.JPanel;

@SuppressWarnings("serial")
final class GraphPanel extends JPanel {
    private static final int RADIUS = 24;
    private AutomatonGraph.GraphModel model = new AutomatonGraph.GraphModel(
    Collections.<AutomatonGraph.GraphNode>emptyList(),
    Collections.<AutomatonGraph.GraphEdge>emptyList());

    GraphPanel() {
        setBackground(AppTheme.BACKGROUND);
        setPreferredSize(new Dimension(900, 480));
    }

    void setModel(AutomatonGraph.GraphModel model) {
        this.model = model;
        int height = Math.max(420, Math.min(780, model.nodes.size() * 65));
        setPreferredSize(new Dimension(900, height));
        revalidate();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (model.nodes.isEmpty()) {
            return;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Map<String, Point> points = layout(model, getWidth(), getHeight());
        Map<String, List<String>> grouped = new LinkedHashMap<String, List<String>>();
        for (AutomatonGraph.GraphEdge edge : model.edges) {
            String key = edge.from + "\u0001" + edge.to;
            if (!grouped.containsKey(key)) {
                grouped.put(key, new ArrayList<String>());
            }
            grouped.get(key).add(edge.symbol);
        }
        for (Map.Entry<String, List<String>> entry : grouped.entrySet()) {
            String[] ends = entry.getKey().split("\u0001", -1);
            Point from = points.get(ends[0]);
            Point to = points.get(ends[1]);
            if (from == null || to == null) {
                continue;
            }
            String label = String.join(", ", entry.getValue());
            if (ends[0].equals(ends[1])) {
                drawLoop(g, from, label);
            } else {
                drawEdge(g, from, to, label);
            }
        }
        for (AutomatonGraph.GraphNode node : model.nodes) {
            Point point = points.get(node.id);
            drawNode(g, node, point);
        }
        g.dispose();
    }

    private Map<String, Point> layout(AutomatonGraph.GraphModel graph, int width, int height) {
        Map<String, List<String>> next = new HashMap<String, List<String>>();
        Map<String, Integer> levels = new HashMap<String, Integer>();
        for (AutomatonGraph.GraphNode node : graph.nodes) {
            next.put(node.id, new ArrayList<String>());
            if (node.start) {
                levels.put(node.id, 0);
            }
        }
        for (AutomatonGraph.GraphEdge edge : graph.edges) {
            if (!edge.from.equals(edge.to)) {
                next.get(edge.from).add(edge.to);
            }
        }
        ArrayDeque<String> queue = new ArrayDeque<String>();
        for (AutomatonGraph.GraphNode node : graph.nodes) {
            if (node.start) {
                queue.add(node.id);
            }
        }
        while (!queue.isEmpty()) {
            String from = queue.removeFirst();
            int level = levels.get(from);
            for (String to : next.get(from)) {
                if (!levels.containsKey(to)) {
                    levels.put(to, level + 1);
                    queue.addLast(to);
                }
            }
        }
        int max = 0;
        for (AutomatonGraph.GraphNode node : graph.nodes) {
            if (!levels.containsKey(node.id)) {
                levels.put(node.id, ++max);
            }
            max = Math.max(max, levels.get(node.id));
        }
        TreeMap<Integer, List<AutomatonGraph.GraphNode>> columns = new TreeMap<Integer, List<AutomatonGraph.GraphNode>>();
        for (AutomatonGraph.GraphNode node : graph.nodes) {
            int level = levels.get(node.id);
            if (!columns.containsKey(level)) {
                columns.put(level, new ArrayList<AutomatonGraph.GraphNode>());
            }
            columns.get(level).add(node);
        }
        int paddingX = RADIUS * 3 + 38;
        int paddingY = RADIUS * 3 + 30;
        int lastLevel = columns.isEmpty() ? 0 : columns.lastKey();
        Map<String, Point> points = new HashMap<String, Point>();
        for (Map.Entry<Integer, List<AutomatonGraph.GraphNode>> entry : columns.entrySet()) {
            int x = lastLevel == 0 ? width / 2 :
            paddingX + (width - 2 * paddingX) * entry.getKey() / lastLevel;
            List<AutomatonGraph.GraphNode> column = entry.getValue();
            for (int i = 0; i < column.size(); i++) {
                int y = column.size() == 1 ? height / 2 :
                paddingY + (height - 2 * paddingY) * i / (column.size() - 1);
                points.put(column.get(i).id, new Point(x, y));
            }
        }
        return points;
    }

    private void drawLoop(Graphics2D g, Point point, String label) {
        double r = RADIUS;
        double x = point.x;
        double y = point.y;
        Path2D path = new Path2D.Double();
        path.moveTo(x - r * 0.65, y - r * 0.65);
        path.curveTo(x - r * 1.75, y - r * 2.8,
        x + r * 1.75, y - r * 2.8,
        x + r * 0.65, y - r * 0.65);
        g.setColor(AppTheme.FOREGROUND);
        g.setStroke(new BasicStroke(1.7f));
        g.draw(path);
        drawArrow(g, x + r * 0.65, y - r * 0.65,
        x + r * 1.75, y - r * 2.8);
        drawLabel(g, label, (int) x, (int) (y - r * 2.0));
    }

    private void drawEdge(Graphics2D g, Point from, Point to, String label) {
        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double length = Math.sqrt(dx * dx + dy * dy);
        if (length < 1) {
            return;
        }
        double ux = dx / length;
        double uy = dy / length;
        int x1 = (int) (from.x + ux * RADIUS);
        int y1 = (int) (from.y + uy * RADIUS);
        int x2 = (int) (to.x - ux * RADIUS);
        int y2 = (int) (to.y - uy * RADIUS);
        g.setColor(AppTheme.FOREGROUND);
        g.setStroke(new BasicStroke(1.7f));
        g.drawLine(x1, y1, x2, y2);
        drawArrow(g, x2, y2, x2 - ux * 12, y2 - uy * 12);
        int labelX = (x1 + x2) / 2 - (int) (uy * 12);
        int labelY = (y1 + y2) / 2 + (int) (ux * 12);
        drawLabel(g, label, labelX, labelY);
    }

    private void drawArrow(Graphics2D g, double x, double y, double previousX, double previousY) {
        double angle = Math.atan2(y - previousY, x - previousX);
        int size = 9;
        int x1 = (int) (x - size * Math.cos(angle - Math.PI / 6));
        int y1 = (int) (y - size * Math.sin(angle - Math.PI / 6));
        int x2 = (int) (x - size * Math.cos(angle + Math.PI / 6));
        int y2 = (int) (y - size * Math.sin(angle + Math.PI / 6));
        Path2D arrow = new Path2D.Double();
        arrow.moveTo(x, y);
        arrow.lineTo(x1, y1);
        arrow.lineTo(x2, y2);
        arrow.closePath();
        g.fill(arrow);
    }

    private void drawLabel(Graphics2D g, String text, int x, int y) {
        Font old = g.getFont();
        g.setFont(old.deriveFont(Font.BOLD, 13f));
        FontMetrics metrics = g.getFontMetrics();
        int textWidth = metrics.stringWidth(text);
        g.setColor(AppTheme.BACKGROUND);
        g.fillRoundRect(x - textWidth / 2 - 4, y - metrics.getAscent(),
        textWidth + 8, metrics.getHeight(), 6, 6);
        g.setColor(AppTheme.ACCENT);
        g.drawString(text, x - textWidth / 2, y);
        g.setFont(old);
    }

    private void drawNode(Graphics2D g, AutomatonGraph.GraphNode node, Point point) {
        if (node.start) {
            g.setColor(AppTheme.FOREGROUND);
            g.setStroke(new BasicStroke(1.7f));
            g.drawLine(point.x - RADIUS - 32, point.y, point.x - RADIUS, point.y);
            drawArrow(g, point.x - RADIUS, point.y, point.x - RADIUS - 12, point.y);
        }
        g.setColor(AppTheme.PANEL);
        g.fillOval(point.x - RADIUS, point.y - RADIUS, RADIUS * 2, RADIUS * 2);
        g.setColor(AppTheme.FOREGROUND);
        g.setStroke(new BasicStroke(1.8f));
        g.drawOval(point.x - RADIUS, point.y - RADIUS, RADIUS * 2, RADIUS * 2);
        if (node.accept) {
            g.drawOval(point.x - RADIUS + 5, point.y - RADIUS + 5,
            RADIUS * 2 - 10, RADIUS * 2 - 10);
        }
        Font font = new Font(Font.SANS_SERIF, Font.BOLD, 14);
        g.setFont(font);
        FontMetrics metrics = g.getFontMetrics();
        while (metrics.stringWidth(node.label) > RADIUS * 2 - 10 && font.getSize() > 8) {
            font = font.deriveFont((float) (font.getSize() - 1));
            g.setFont(font);
            metrics = g.getFontMetrics();
        }
        g.setColor(AppTheme.FOREGROUND);
        g.drawString(node.label, point.x - metrics.stringWidth(node.label) / 2,
        point.y + (metrics.getAscent() - metrics.getDescent()) / 2);
    }
}
