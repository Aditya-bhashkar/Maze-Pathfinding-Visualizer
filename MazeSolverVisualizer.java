import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;

public class MazeSolverVisualizer extends JFrame {
    private static final int ROWS = 8;
    private static final int COLS = 8;
    private static final int CELL = 60;
    private final int N = ROWS * COLS;

    private int[][] maze = new int[ROWS][COLS];        // 0 empty, 1 wall
    private boolean[][] visited = new boolean[ROWS][COLS];
    private int[][] visitOrder = new int[ROWS][COLS];
    private boolean[][] onPath = new boolean[ROWS][COLS];

    private Point start = new Point(0, 0);
    private Point end = new Point(ROWS - 1, COLS - 1);
    private int visitCount = 0;

    private Mode currentMode = Mode.DRAW;
    private MazePanel panel;

    enum Mode { DRAW, SET_START, SET_END }

    public MazeSolverVisualizer() {
        super("Maze Solver Visualizer (8×8) — fixed");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        panel = new MazePanel();
        add(panel, BorderLayout.CENTER);

        JPanel controls = new JPanel(new GridLayout(2, 4, 6, 6));
        JButton bfs = new JButton("BFS");
        JButton dfs = new JButton("DFS");
        JButton astar = new JButton("A*");
        JButton reset = new JButton("Clear Walls");
        JButton clear = new JButton("Clear Visits/Path");
        JButton draw = new JButton("Draw Walls");
        JButton sbtn = new JButton("Set Start");
        JButton ebtn = new JButton("Set End");

        controls.add(bfs); controls.add(dfs); controls.add(astar); controls.add(reset);
        controls.add(clear); controls.add(draw); controls.add(sbtn); controls.add(ebtn);

        add(controls, BorderLayout.SOUTH);

        bfs.addActionListener(e -> runSolve("BFS"));
        dfs.addActionListener(e -> runSolve("DFS"));
        astar.addActionListener(e -> runSolve("A*"));
        reset.addActionListener(e -> resetMaze());
        clear.addActionListener(e -> clearVisitsAndPath());
        draw.addActionListener(e -> currentMode = Mode.DRAW);
        sbtn.addActionListener(e -> currentMode = Mode.SET_START);
        ebtn.addActionListener(e -> currentMode = Mode.SET_END);

        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    private void resetMaze() {
        for (int r = 0; r < ROWS; r++) Arrays.fill(maze[r], 0);
        start = new Point(0, 0);
        end = new Point(ROWS - 1, COLS - 1);
        clearVisitsAndPath();
        panel.repaint();
    }

    private void clearVisitsAndPath() {
        for (int r = 0; r < ROWS; r++) {
            Arrays.fill(visited[r], false);
            Arrays.fill(visitOrder[r], 0);
            Arrays.fill(onPath[r], false);
        }
        visitCount = 0;
        panel.repaint();
    }

    private int idx(int r, int c) { return r * COLS + c; }
    private Point fromIdx(int id) { return new Point(id / COLS, id % COLS); }

    private java.util.List<Integer> neighborsIdx(int index) {
        int r = index / COLS, c = index % COLS;
        java.util.List<Integer> out = new ArrayList<>();
        int[] dr = {-1, 1, 0, 0}, dc = {0, 0, -1, 1};
        for (int i = 0; i < 4; i++) {
            int nr = r + dr[i], nc = c + dc[i];
            if (nr >= 0 && nr < ROWS && nc >= 0 && nc < COLS && maze[nr][nc] == 0) {
                out.add(idx(nr, nc));
            }
        }
        return out;
    }

    private void runSolve(String algo) {
        clearVisitsAndPath();

        new Thread(() -> {
            boolean found = false;
            switch (algo) {
                case "BFS": found = bfs(); break;
                case "DFS": found = dfs(); break;
                case "A*": found = astar(); break;
            }
            final boolean f = found;
            SwingUtilities.invokeLater(() -> {
                panel.repaint();
                if (!f) JOptionPane.showMessageDialog(this, "No path found (" + algo + ")");
            });
        }).start();
    }

    // ---------------- BFS using integer indices ----------------
    private boolean bfs() {
        int s = idx(start.x, start.y), t = idx(end.x, end.y);
        int[] parent = new int[N];
        Arrays.fill(parent, -1);
        Queue<Integer> q = new LinkedList<>();
        boolean[] vis = new boolean[N];

        q.add(s);
        vis[s] = true;
        visitOrder[start.x][start.y] = ++visitCount;
        visited[start.x][start.y] = true;

        while (!q.isEmpty()) {
            int cur = q.poll();
            if (cur == t) break;
            for (int nb : neighborsIdx(cur)) {
                if (!vis[nb]) {
                    vis[nb] = true;
                    parent[nb] = cur;
                    Point p = fromIdx(nb);
                    visited[p.x][p.y] = true;
                    visitOrder[p.x][p.y] = ++visitCount;
                    q.add(nb);
                    panel.repaint();
                    sleep(120);
                }
            }
        }
        buildPathFromParent(parent, t);
        return onPath[end.x][end.y];
    }

    // ---------------- DFS (iterative) ----------------
    private boolean dfs() {
        int s = idx(start.x, start.y), t = idx(end.x, end.y);
        int[] parent = new int[N];
        Arrays.fill(parent, -1);
        boolean[] seen = new boolean[N];
        Stack<Integer> st = new Stack<>();
        st.push(s);
        seen[s] = true;
        visited[start.x][start.y] = true;
        visitOrder[start.x][start.y] = ++visitCount;

        while (!st.isEmpty()) {
            int cur = st.pop();
            if (cur == t) break;
            for (int nb : neighborsIdx(cur)) {
                if (!seen[nb]) {
                    seen[nb] = true;
                    parent[nb] = cur;
                    Point p = fromIdx(nb);
                    visited[p.x][p.y] = true;
                    visitOrder[p.x][p.y] = ++visitCount;
                    st.push(nb);
                    panel.repaint();
                    sleep(120);
                }
            }
        }
        buildPathFromParent(parent, t);
        return onPath[end.x][end.y];
    }

    // ---------------- A* ----------------
    private static class ANode { int i,g,f; ANode(int i,int g,int f){this.i=i;this.g=g;this.f=f;} }
    private boolean astar() {
        int s = idx(start.x, start.y), t = idx(end.x, end.y);
        int[] parent = new int[N]; Arrays.fill(parent, -1);
        int[] g = new int[N]; Arrays.fill(g, Integer.MAX_VALUE);
        boolean[] closed = new boolean[N];

        PriorityQueue<ANode> open = new PriorityQueue<>(Comparator.<ANode>comparingInt(a->a.f).thenComparingInt(a->a.g));
        g[s] = 0;
        open.add(new ANode(s, 0, heuristicIdx(s)));

        while (!open.isEmpty()) {
            ANode curNode = open.poll();
            int cur = curNode.i;
            if (closed[cur]) continue;
            closed[cur] = true;

            Point cp = fromIdx(cur);
            visited[cp.x][cp.y] = true;
            visitOrder[cp.x][cp.y] = ++visitCount;
            panel.repaint();
            sleep(120);

            if (cur == t) break;

            for (int nb : neighborsIdx(cur)) {
                if (closed[nb]) continue;
                int tentative = g[cur] + 1;
                if (tentative < g[nb]) {
                    g[nb] = tentative;
                    parent[nb] = cur;
                    int fscore = tentative + heuristicIdx(nb);
                    open.add(new ANode(nb, tentative, fscore));
                }
            }
        }
        buildPathFromParent(parent, t);
        return onPath[end.x][end.y];
    }

    private int heuristicIdx(int id) {
        Point p = fromIdx(id);
        return Math.abs(p.x - end.x) + Math.abs(p.y - end.y);
    }

    private void buildPathFromParent(int[] parent, int target) {
        for (int r = 0; r < ROWS; r++) Arrays.fill(onPath[r], false);
        if (target < 0 || parent == null) return;
        if (parent[target] == -1 && target != idx(start.x, start.y)) {
            // no path
            return;
        }
        int cur = target;
        while (cur != -1) {
            Point p = fromIdx(cur);
            onPath[p.x][p.y] = true;
            cur = parent[cur];
        }
    }

    private void sleep(int ms) { try { Thread.sleep(ms); } catch (InterruptedException ignored) {} }

    // ---------------- UI panel ----------------
    class MazePanel extends JPanel {
        MazePanel() {
            setPreferredSize(new Dimension(COLS * CELL, ROWS * CELL));
            setBackground(Color.LIGHT_GRAY);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    int c = e.getX() / CELL;
                    int r = e.getY() / CELL;
                    if (r < 0 || r >= ROWS || c < 0 || c >= COLS) return;

                    switch (currentMode) {
                        case DRAW:
                            if (!(r == start.x && c == start.y) && !(r == end.x && c == end.y)) {
                                maze[r][c] = (maze[r][c] == 0) ? 1 : 0;
                                clearVisitsAndPath();
                            }
                            break;
                        case SET_START:
                            if (maze[r][c] == 0 && !(r == end.x && c == end.y)) {
                                start = new Point(r, c);
                                clearVisitsAndPath();
                            }
                            break;
                        case SET_END:
                            if (maze[r][c] == 0 && !(r == start.x && c == start.y)) {
                                end = new Point(r, c);
                                clearVisitsAndPath();
                            }
                            break;
                    }
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);

            // draw cells
            for (int r = 0; r < ROWS; r++) {
                for (int c = 0; c < COLS; c++) {
                    if (maze[r][c] == 1) g.setColor(Color.DARK_GRAY);         
                    else if (onPath[r][c]) g.setColor(Color.YELLOW);          
                    else if (visited[r][c]) g.setColor(Color.CYAN);           
                    else g.setColor(Color.WHITE);                             
                    g.fillRect(c * CELL, r * CELL, CELL, CELL);

                    g.setColor(Color.GRAY);
                    g.drawRect(c * CELL, r * CELL, CELL, CELL);

                    if (visitOrder[r][c] > 0) {
                        String s = String.valueOf(visitOrder[r][c]);
                        FontMetrics fm = g.getFontMetrics();
                        int sx = c * CELL + (CELL - fm.stringWidth(s)) / 2;
                        int sy = r * CELL + (CELL + fm.getAscent()) / 2 - 2;
                        g.setColor(Color.BLUE);
                        g.drawString(s, sx, sy);
                    }
                }
            }


            g.setColor(new Color(0, 180, 0, 220));
            g.fillRect(start.y * CELL, start.x * CELL, CELL, CELL);
            g.setColor(new Color(180, 0, 0, 220));
            g.fillRect(end.y * CELL, end.x * CELL, CELL, CELL);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(MazeSolverVisualizer::new);
    }
}
