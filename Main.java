package local.numberdots;

import android.app.Activity;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.*;

public class Main extends Activity {
  static final int INK = 0xff182941, WHITE = Color.WHITE, TEAL = 0xff006957;
  static final int[] COLORS = {
    0xffffbf40,
    0xff72c5ff,
    0xffff8878,
    0xff68d6b9,
    0xffbf9cf5,
    0xffffa458,
    0xff94d95e,
    0xffff99c8,
    0xff67d7e3,
    0xffffdb56
  };
  static final int[] VOICES = {
    R.raw.n1, R.raw.n2, R.raw.n3, R.raw.n4, R.raw.n5, R.raw.n6, R.raw.n7, R.raw.n8, R.raw.n9,
    R.raw.n10
  };
  final ArrayDeque<Integer> pending = new ArrayDeque<>();
  MediaPlayer player;
  Board board;

  public void onCreate(Bundle state) {
    super.onCreate(state);
    board = new Board();
    setContentView(board);
    if (state != null) {
      board.order = state.getIntArray("order");
      board.down = state.getBoolean("down");
      board.done = state.getInt("done");
      board.update();
    }
  }

  protected void onSaveInstanceState(Bundle b) {
    super.onSaveInstanceState(b);
    b.putIntArray("order", board.order);
    b.putBoolean("down", board.down);
    b.putInt("done", board.done);
  }

  void silence() {
    pending.clear();
    if (player != null) {
      player.release();
      player = null;
    }
  }

  protected void onStop() {
    silence();
    super.onStop();
  }

  // Queue rapid taps so the next number never cuts off the previous one.
  void speak() {
    while (player == null && !pending.isEmpty()) {
      player = MediaPlayer.create(this, VOICES[pending.remove() - 1]);
      if (player == null) continue;
      player.setOnCompletionListener(
          m -> {
            if (player == m) {
              m.release();
              player = null;
              speak();
            }
          });
      player.start();
    }
  }

  class Board extends FrameLayout {
    final int[][] slots = {
      {138, 278}, {359, 303}, {576, 265}, {228, 430}, {481, 447}, {119, 585}, {349, 570},
      {594, 602}, {236, 726}, {477, 737}
    };
    final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Button[] dots = new Button[10];
    final Button up, back, again;
    final TextView prompt;
    int[] order = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10};
    boolean down;
    int done;
    float scale, dx, dy;

    Board() {
      super(Main.this);
      setWillNotDraw(false);
      setBackgroundColor(WHITE);
      setOnApplyWindowInsetsListener(
          (v, insets) -> {
            Insets i =
                insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            setPadding(i.left, i.top, i.right, i.bottom);
            return insets;
          });
      again = control("New round", v -> shuffle());
      up = control("1 → 10", v -> direction(false));
      back = control("10 → 1", v -> direction(true));
      prompt = new TextView(Main.this);
      prompt.setGravity(Gravity.CENTER);
      prompt.setTypeface(Typeface.DEFAULT_BOLD);
      prompt.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
      addView(prompt);
      for (int i = 0; i < 10; i++) {
        final int slot = i;
        dots[i] = control("", v -> choose(order[slot]));
      }
      shuffle();
    }

    Button control(String text, OnClickListener action) {
      Button b = new Button(Main.this);
      b.setAllCaps(false);
      b.setText(text);
      b.setTypeface(Typeface.DEFAULT_BOLD);
      b.setPadding(0, 0, 0, 0);
      b.setGravity(Gravity.CENTER);
      b.setOnClickListener(action);
      addView(b);
      return b;
    }

    void shuffle() {
      silence();
      Random rand = new Random();
      int[] old = order.clone();
      do {
        for (int i = 9; i > 0; i--) {
          int j = rand.nextInt(i + 1);
          int swap = order[i];
          order[i] = order[j];
          order[j] = swap;
        }
      } while (Arrays.equals(old, order));
      done = 0;
      update();
    }

    void direction(boolean descending) {
      if (down == descending) return;
      silence();
      down = descending;
      done = 0;
      update();
    }

    int number(int index) {
      return down ? 10 - index : index + 1;
    }

    void choose(int n) {
      if (done == 10) return;
      if (n != number(done)) {
        prompt.setText("Try again · Find " + number(done));
        return;
      }
      pending.add(n);
      speak();
      done++;
      update();
    }

    void style(Button b, int color, int text, boolean circle) {
      GradientDrawable bg = new GradientDrawable();
      bg.setColor(color);
      if (circle) bg.setShape(GradientDrawable.OVAL);
      else bg.setCornerRadius(18 * scale);
      bg.setStroke(Math.max(2, Math.round(3 * scale)), INK);
      b.setBackground(bg);
      b.setTextColor(text);
      b.setPadding(0, 0, 0, 0);
    }

    void update() {
      style(again, done == 10 ? TEAL : WHITE, done == 10 ? WHITE : INK, false);
      style(up, down ? WHITE : INK, down ? INK : WHITE, false);
      style(back, down ? INK : WHITE, down ? WHITE : INK, false);
      up.setSelected(!down);
      back.setSelected(down);
      up.setContentDescription("Ascending, 1 to 10");
      back.setContentDescription("Descending, 10 to 1");
      prompt.setTextColor(TEAL);
      prompt.setText(
          done == 10
              ? "Great job!  ★"
              : (down ? "Count down" : "Count up") + " · Tap " + number(done));
      for (int i = 0; i < 10; i++) {
        int n = order[i];
        boolean checked = (down ? 10 - n : n - 1) < done;
        Button b = dots[i];
        b.setText(checked ? "✓" : String.valueOf(n));
        b.setEnabled(!checked);
        b.setContentDescription(checked ? n + " complete" : String.valueOf(n));
        style(b, checked ? WHITE : COLORS[n - 1], checked ? TEAL : INK, true);
      }
      invalidate();
    }

    void place(TextView v, int x, int y, int w, int h, int font) {
      int l = Math.round(dx + (x - w / 2f) * scale), t = Math.round(dy + (y - h / 2f) * scale);
      int width = Math.round(w * scale), height = Math.round(h * scale);
      v.setTextSize(0, font * scale);
      v.measure(
          MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
          MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
      v.layout(l, t, l + width, t + height);
    }

    protected void onLayout(boolean changed, int l, int t, int r, int b) {
      float w = getWidth() - getPaddingLeft() - getPaddingRight();
      float h = getHeight() - getPaddingTop() - getPaddingBottom();
      float previous = scale;
      scale = Math.min(w / 720, h / 960);
      dx = getPaddingLeft() + (w - 720 * scale) / 2;
      dy = getPaddingTop() + (h - 960 * scale) / 2;
      if (previous != scale) update();
      place(again, 583, 61, 196, 66, 26);
      place(up, 111, 151, 150, 64, 26);
      place(back, 272, 151, 150, 64, 26);
      place(prompt, 521, 151, 334, 70, 28);
      for (int i = 0; i < 10; i++) place(dots[i], slots[i][0], slots[i][1], 133, 133, 63);
    }

    protected void onDraw(Canvas c) {
      c.save();
      c.translate(dx, dy);
      c.scale(scale, scale);
      android.graphics.drawable.Drawable icon = getDrawable(R.drawable.dots);
      icon.setBounds(36, 33, 92, 89);
      icon.draw(c);
      paint.setColor(INK);
      paint.setTypeface(Typeface.DEFAULT_BOLD);
      paint.setTextSize(39);
      paint.setTextAlign(Paint.Align.LEFT);
      c.drawText("Number Dots", 110, 75, paint);
      paint.setStrokeWidth(2);
      c.drawLine(36, 834, 684, 834, paint);
      paint.setStrokeWidth(4);
      c.drawLine(63, 878, 657, 878, paint);
      paint.setTextAlign(Paint.Align.CENTER);
      paint.setTextSize(29);
      for (int i = 0; i < 10; i++) {
        int x = 63 + i * 66;
        paint.setColor(i < done ? TEAL : INK);
        c.drawCircle(x, 878, i < done ? 10 : 6, paint);
        if (i == done) {
          c.drawRoundRect(x - 27, 896, x + 27, 946, 12, 12, paint);
          paint.setColor(WHITE);
        }
        c.drawText("" + number(i), x, 931, paint);
      }
      c.restore();
    }
  }
}
