package local.numberdots;

import java.util.Random;

/** Logical coordinates in the board's 720 by 960 drawing space. */
final class DotLayout {
  private static final int[][] ORIGINAL = {
    {138, 278}, {359, 303}, {576, 265}, {228, 430}, {481, 447},
    {119, 585}, {349, 570}, {594, 602}, {236, 726}, {477, 737}
  };
  final int diameter;
  final int[] x, y;

  DotLayout(int count, long seed) {
    Random random = new Random(seed);
    x = new int[count];
    y = new int[count];
    int columns = (int) Math.ceil(Math.sqrt(count));
    int rows = (count + columns - 1) / columns;
    int height = 620 / rows;
    diameter =
        count == 10
            ? 133
            : Math.min(Math.min(660 / columns, height) - 16, (int) (465 / Math.sqrt(count)));
    if (count == 10) {
      for (int i = 0; i < count; i++) {
        x[i] = ORIGINAL[i][0];
        y[i] = ORIGINAL[i][1];
      }
    } else {
      int index = 0;
      for (int row = 0; row < rows; row++) {
        int length = (count - index + rows - row - 1) / (rows - row);
        for (int j = 0; j < length; j++) {
          x[index] = 30 + (2 * j + 1) * 660 / (2 * length);
          y[index] = 198 + row * height + height / 2;
          index++;
        }
      }
    }
    // Move within each neighborhood. The current layout is always a safe fallback.
    boolean flip = random.nextBoolean(), reverse = random.nextBoolean();
    for (int i = 0; i < count; i++) {
      if (flip) x[i] = 720 - x[i];
      if (reverse) y[i] = 1016 - y[i];
    }
    int radius = (diameter + 1) / 2;
    int spread = Math.min(55, diameter / 3);
    for (int i = 0; i < count; i++) {
      for (int trial = 0; trial < 40; trial++) {
        int a = x[i] + random.nextInt(2 * spread + 1) - spread;
        int b = y[i] + random.nextInt(2 * spread + 1) - spread;
        if (a < radius + 26 || a > 694 - radius || b < 198 + radius || b > 818 - radius) continue;
        if (clear(i, a, b)) {
          x[i] = a;
          y[i] = b;
          break;
        }
      }
    }
  }

  private boolean clear(int index, int a, int b) {
    for (int j = 0; j < x.length; j++) {
      if (j == index) continue;
      int dx = x[j] - a, dy = y[j] - b;
      if (dx * dx + dy * dy < (diameter + 15) * (diameter + 15)) return false;
    }
    return true;
  }
}
