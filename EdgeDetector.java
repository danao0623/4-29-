import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

public class EdgeDetector {

    static final int INF = 99999;

    public static void main(String[] args) throws Exception {
        String inputPath = "smile.png";

        BufferedImage img = ImageIO.read(new File(inputPath));
        int width = img.getWidth();
        int height = img.getHeight();

        int[][] gray = toGray(img);

        boolean[][] edge = sobelEdge(gray, width, height, 100);
        saveEdgeImage(edge, width, height, "edges.png");

        int[][] leftRight = leftRightScan(edge, width, height);
        saveDistanceAsEdgeImage(leftRight, width, height, "q1_left_right_scan.png");

        int[][] upDown = upDownScan(edge, width, height);
        saveDistanceAsEdgeImage(upDown, width, height, "q1_up_down_scan.png");

        boolean[][] houghEdges = houghTransform(edge, width, height);
        saveEdgeImage(houghEdges, width, height, "q2_hough_edges.png");

        System.out.println("完成輸出：");
        System.out.println("1. edges.png");
        System.out.println("2. q1_left_right_scan.png");
        System.out.println("3. q1_up_down_scan.png");
        System.out.println("4. q2_hough_edges.png");
    }

    static int[][] toGray(BufferedImage img) {
        int width = img.getWidth();
        int height = img.getHeight();
        int[][] gray = new int[height][width];

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgb = img.getRGB(x, y);
                int r = (rgb >> 16) & 0xff;
                int g = (rgb >> 8) & 0xff;
                int b = rgb & 0xff;
                gray[y][x] = (int)(0.299 * r + 0.587 * g + 0.114 * b);
            }
        }
        return gray;
    }

    static boolean[][] sobelEdge(int[][] gray, int width, int height, int threshold) {
        boolean[][] edge = new boolean[height][width];

        int[][] gx = {
                {-1, 0, 1},
                {-2, 0, 2},
                {-1, 0, 1}
        };

        int[][] gy = {
                {-1, -2, -1},
                { 0,  0,  0},
                { 1,  2,  1}
        };

        for (int y = 1; y < height - 1; y++) {
            for (int x = 1; x < width - 1; x++) {

                int sumX = 0;
                int sumY = 0;

                for (int ky = -1; ky <= 1; ky++) {
                    for (int kx = -1; kx <= 1; kx++) {
                        int pixel = gray[y + ky][x + kx];
                        sumX += pixel * gx[ky + 1][kx + 1];
                        sumY += pixel * gy[ky + 1][kx + 1];
                    }
                }

                int magnitude = (int)Math.sqrt(sumX * sumX + sumY * sumY);
                edge[y][x] = magnitude > threshold;
            }
        }

        return edge;
    }

    // 第一題（一）：左右掃描
    static int[][] leftRightScan(boolean[][] edge, int width, int height) {
        int[][] dist = new int[height][width];

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                dist[y][x] = edge[y][x] ? 0 : INF;
            }
        }

        // 左到右
        for (int y = 0; y < height; y++) {
            for (int x = 1; x < width; x++) {
                dist[y][x] = Math.min(dist[y][x], dist[y][x - 1] + 1);
            }
        }

        // 右到左
        for (int y = 0; y < height; y++) {
            for (int x = width - 2; x >= 0; x--) {
                dist[y][x] = Math.min(dist[y][x], dist[y][x + 1] + 1);
            }
        }

        return dist;
    }

    // 第一題（二）：上下掃描
    static int[][] upDownScan(boolean[][] edge, int width, int height) {
        int[][] dist = new int[height][width];

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                dist[y][x] = edge[y][x] ? 0 : INF;
            }
        }

        // 上到下
        for (int y = 1; y < height; y++) {
            for (int x = 0; x < width; x++) {
                dist[y][x] = Math.min(dist[y][x], dist[y - 1][x] + 1);
            }
        }

        // 下到上
        for (int y = height - 2; y >= 0; y--) {
            for (int x = 0; x < width; x++) {
                dist[y][x] = Math.min(dist[y][x], dist[y + 1][x] + 1);
            }
        }

        return dist;
    }

    static boolean[][] houghTransform(boolean[][] edge, int width, int height) {
    int maxRho = (int)Math.sqrt(width * width + height * height);
    int rhoSize = maxRho * 2;
    int thetaSize = 180;

    int[][] accumulator = new int[rhoSize][thetaSize];

    // 投票：rho = x cos(theta) + y sin(theta)
    for (int y = 0; y < height; y++) {
        for (int x = 0; x < width; x++) {
            if (edge[y][x]) {
                for (int theta = 0; theta < thetaSize; theta++) {
                    double rad = Math.toRadians(theta);
                    int rho = (int)Math.round(x * Math.cos(rad) + y * Math.sin(rad));
                    rho += maxRho;

                    if (rho >= 0 && rho < rhoSize) {
                        accumulator[rho][theta]++;
                    }
                }
            }
        }
    }

    boolean[][] result = new boolean[height][width];

    int voteThreshold = Math.max(width, height) / 2;

    // 只保留原本 edge 上，符合強直線參數的點
    for (int y = 0; y < height; y++) {
        for (int x = 0; x < width; x++) {

            if (!edge[y][x]) continue;

            boolean keep = false;

            for (int theta = 0; theta < thetaSize; theta++) {
                double rad = Math.toRadians(theta);
                int rho = (int)Math.round(x * Math.cos(rad) + y * Math.sin(rad));
                rho += maxRho;

                if (rho >= 0 && rho < rhoSize) {
                    if (accumulator[rho][theta] > voteThreshold) {
                        keep = true;
                        break;
                    }
                }
            }

            result[y][x] = keep;
        }
    }

    return result;
}

    static void drawLine(boolean[][] result, int width, int height, int rho, int theta) {
        double rad = Math.toRadians(theta);
        double cos = Math.cos(rad);
        double sin = Math.sin(rad);

        for (int x = 0; x < width; x++) {
            if (Math.abs(sin) > 0.0001) {
                int y = (int)((rho - x * cos) / sin);
                if (y >= 0 && y < height) {
                    result[y][x] = true;
                }
            }
        }

        for (int y = 0; y < height; y++) {
            if (Math.abs(cos) > 0.0001) {
                int x = (int)((rho - y * sin) / cos);
                if (x >= 0 && x < width) {
                    result[y][x] = true;
                }
            }
        }
    }

    // 一般 edge 圖：黑底白線
    static void saveEdgeImage(boolean[][] edge, int width, int height, String filename) throws Exception {
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                out.setRGB(x, y, edge[y][x] ? 0xFFFFFF : 0x000000);
            }
        }

        ImageIO.write(out, "png", new File(filename));
    }

    // distance 結果也轉成 edge 顯示：黑底白線
    static void saveDistanceAsEdgeImage(int[][] dist, int width, int height, String filename) throws Exception {
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);

        int threshold = 3;
        // threshold 越小，線越細
        // threshold 越大，線越粗

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {

                if (dist[y][x] <= threshold) {
                    out.setRGB(x, y, 0xFFFFFF);
                } else {
                    out.setRGB(x, y, 0x000000);
                }
            }
        }

        ImageIO.write(out, "png", new File(filename));
    }
}
