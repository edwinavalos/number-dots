package local.numberdots;

import java.util.Arrays;

public class LayoutTest {
  public static void main(String[] args) {
    for (int count = 2; count <= 21; count++) {
      for (int seed = 0; seed < 1000; seed++) {
        DotLayout a = new DotLayout(count, seed);
        DotLayout b = new DotLayout(count, seed);
        assert Arrays.equals(a.x, b.x) && Arrays.equals(a.y, b.y);
        int r = (a.diameter + 1) / 2;
        for (int i = 0; i < count; i++) {
          assert a.x[i] - r >= 26 && a.x[i] + r <= 694;
          assert a.y[i] - r >= 198 && a.y[i] + r <= 818;
          for (int j = 0; j < i; j++) {
            assert Math.hypot(a.x[i] - a.x[j], a.y[i] - a.y[j]) >= a.diameter + 15;
          }
        }
      }
    }
    System.out.println("20,000 boards passed");
  }
}
