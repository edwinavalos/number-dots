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
  boolean prompting;
  int nextPrompt = -1;
  final ArrayDeque<Integer> pending = new ArrayDeque<>();
  MediaPlayer player;
  Board board;

  public void onCreate(Bundle state) {
    super.onCreate(state);
    board = new Board();
    setContentView(board);
    if (state != null) {
      board.order = state.getIntArray("order");
      board.seed = state.getLong("seed");
      board.layout = new DotLayout(board.order.length, board.seed);
      board.down = state.getBoolean("down");
      board.done = state.getInt("done");
      board.update();
    }
  }

  protected void onSaveInstanceState(Bundle b) {
    super.onSaveInstanceState(b);
    b.putLong("seed", board.seed);
    b.putIntArray("order", board.order);
    b.putBoolean("down", board.down);
    b.putInt("done", board.done);
  }

  void silence() {
    pending.clear();
    nextPrompt = -1;
    prompting = false;
    if (player != null) {
      player.release();
      player = null;
    }
  }

  protected void onStop() {
    silence();
    super.onStop();
  }

  @Override
  protected void onStart() {
    super.onStart();
    board.post(board::ask);
  }

  // Keep correct-number feedback in order, but skip prompts for obsolete targets.
  void speak() {
    if (player != null) return;
    boolean question = pending.isEmpty();
    if (question && nextPrompt < 0) return;
    int n = question ? nextPrompt : pending.remove();
    if (question) nextPrompt = -1;
    prompting = question;
    int id = getResources().getIdentifier((question ? "find" : "n") + n, "raw", getPackageName());
    player = MediaPlayer.create(this, id);
    if (player == null) {
      speak();
      return;
    }
    player.setOnCompletionListener(
        m -> {
          if (player == m) {
            m.release();
            player = null;
            prompting = false;
            speak();
          }
        });
    player.start();
  }

  class Board extends FrameLayout {
    final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Button[] dots = new Button[21];
    final Button up, back, again;
    final TextView prompt;
    final android.content.SharedPreferences prefs = getPreferences(MODE_PRIVATE);
    int low = prefs.getInt("low", 1), high = prefs.getInt("high", 10);
    int[] order;
    long seed;
    DotLayout layout;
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
      up = control("", v -> direction(false));
      back = control("", v -> direction(true));
      prompt = new TextView(Main.this);
      prompt.setGravity(Gravity.CENTER);
      prompt.setTypeface(Typeface.DEFAULT_BOLD);
      prompt.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
      prompt.setOnClickListener(v -> ask());
      addView(prompt);
      for (int i = 0; i < dots.length; i++) {
        final int slot = i;
        dots[i] = control("", v -> choose(order[slot]));
      }
      shuffle();
    }

    void ask() {
      if (!isAttachedToWindow() || done >= order.length) return;
      nextPrompt = number(done);
      speak();
    }

    void parent() {
      silence();
      LinearLayout box = new LinearLayout(Main.this);
      box.setOrientation(LinearLayout.VERTICAL);
      box.setPadding(48, 12, 48, 12);
      EditText[] fields = new EditText[2];
      for (int i = 0; i < 2; i++) {
        TextView label = new TextView(Main.this);
        label.setText(i == 0 ? "Lowest number" : "Highest number");
        box.addView(label);
        EditText f = fields[i] = new EditText(Main.this);
        f.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        f.setText("" + (i == 0 ? low : high));
        f.setSelectAllOnFocus(true);
        box.addView(f);
      }
      android.app.AlertDialog dialog =
          new android.app.AlertDialog.Builder(Main.this)
              .setTitle("Parent mode")
              .setMessage("Choose a range from 0 to 20. Fewer numbers make bigger dots.")
              .setView(box)
              .setNegativeButton("Cancel", null)
              .setPositiveButton("Start round", null)
              .show();
      dialog.setOnDismissListener(d -> ask());
      dialog
          .getButton(-1)
          .setOnClickListener(
              v -> {
                int a, b;
                try {
                  a = Integer.parseInt(fields[0].getText().toString());
                  b = Integer.parseInt(fields[1].getText().toString());
                } catch (NumberFormatException e) {
                  fields[1].setError("Enter both numbers");
                  return;
                }
                if (a < 0 || b > 20 || a >= b) {
                  fields[1].setError("Choose two numbers from 0 to 20, lowest first");
                  return;
                }
                prefs.edit().putInt("low", a).putInt("high", b).apply();
                low = a;
                high = b;
                dialog.setOnDismissListener(null);
                dialog.dismiss();
                shuffle();
              });
    }

    Button control(String text, OnClickListener action) {
      Button b =
          new Button(Main.this) {
            @Override
            public boolean dispatchTouchEvent(MotionEvent e) {
              // Ignore transparent corners so a neighboring circle can receive the tap.
              if (e.getActionMasked() == MotionEvent.ACTION_DOWN
                  && getWidth() == getHeight()
                  && Math.hypot(e.getX() - getWidth() / 2f, e.getY() - getHeight() / 2f)
                      > getWidth() / 2f) return false;
              return super.dispatchTouchEvent(e);
            }
          };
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
      seed = rand.nextLong();
      layout = new DotLayout(high - low + 1, seed);
      int[] old = order;
      order = new int[high - low + 1];
      for (int i = 0; i < order.length; i++) order[i] = low + i;
      do {
        for (int i = order.length - 1; i > 0; i--) {
          int j = rand.nextInt(i + 1);
          int swap = order[i];
          order[i] = order[j];
          order[j] = swap;
        }
      } while (Arrays.equals(old, order));
      done = 0;
      update();
      requestLayout();
      ask();
    }

    void direction(boolean descending) {
      if (down == descending) return;
      silence();
      down = descending;
      done = 0;
      update();
      requestLayout();
      ask();
    }

    int number(int index) {
      return down ? high - index : index + low;
    }

    void choose(int n) {
      if (done == order.length) return;
      if (n != number(done)) {
        prompt.setText("Try again · Find " + number(done));
        return;
      }
      if (prompting) silence();
      nextPrompt = -1;
      pending.add(n);
      speak();
      done++;
      ask();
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
      style(again, done == order.length ? TEAL : WHITE, done == order.length ? WHITE : INK, false);
      style(up, down ? WHITE : INK, down ? INK : WHITE, false);
      style(back, down ? INK : WHITE, down ? WHITE : INK, false);
      up.setSelected(!down);
      back.setSelected(down);
      up.setText(low + " → " + high);
      up.setContentDescription("Ascending, " + low + " to " + high);
      back.setText(high + " → " + low);
      back.setContentDescription("Descending, " + high + " to " + low);
      prompt.setTextColor(TEAL);
      prompt.setText(
          done == order.length
              ? "Great job!  ★"
              : (down ? "Count down" : "Count up") + " · Tap " + number(done));
      for (int i = 0; i < dots.length; i++) {
        dots[i].setVisibility(i < order.length ? VISIBLE : GONE);
        if (i >= order.length) continue;
        int n = order[i];
        boolean checked = (down ? high - n : n - low) < done;
        Button b = dots[i];
        b.setText(checked ? "✓" : String.valueOf(n));
        b.setEnabled(!checked);
        b.setContentDescription(checked ? n + " complete" : String.valueOf(n));
        style(b, checked ? WHITE : COLORS[(n + 9) % 10], checked ? TEAL : INK, true);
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
      int size = layout.diameter;
      for (int i = 0; i < order.length; i++) {
        place(dots[i], layout.x[i], layout.y[i], size, size, size * 45 / 100);
      }
    }

    boolean hasTen() {
      return low <= 10 && high >= 10;
    }

    float spacing() {
      return (hasTen() ? 608f : 538f) / (order.length - 1);
    }

    float tenX() {
      return hasTen() ? 56 + spacing() * (down ? high - 10 : 10 - low) : 663;
    }

    boolean parentPress;

    @Override
    public boolean onTouchEvent(MotionEvent event) {
      boolean hit =
          scale > 0
              && Math.abs((event.getX() - dx) / scale - tenX()) < Math.min(34, spacing() / 2)
              && (event.getY() - dy) / scale >= 848
              && (event.getY() - dy) / scale <= 960;
      switch (event.getActionMasked()) {
        case MotionEvent.ACTION_DOWN:
          parentPress = hit;
          return hit;
        case MotionEvent.ACTION_UP:
          if (parentPress && hit) parent();
          parentPress = false;
          break;
        case MotionEvent.ACTION_CANCEL:
          parentPress = false;
          break;
      }
      return true;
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
      c.drawLine(56, 878, 56 + spacing() * (order.length - 1), 878, paint);
      paint.setTextAlign(Paint.Align.CENTER);
      if (!hasTen()) {
        paint.setTextSize(24);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2);
        c.drawCircle(663, 911, 28, paint);
        paint.setStyle(Paint.Style.FILL);
        c.drawText("10", 663, 920, paint);
      }
      int font = (int) Math.min(29, spacing() * .70f);
      paint.setTextSize(font);
      float radius = Math.min(27, spacing() * .48f);
      for (int i = 0; i < order.length; i++) {
        float x = 56 + i * spacing();
        paint.setColor(i < done ? TEAL : INK);
        c.drawCircle(x, 878, i < done ? 10 : 6, paint);
        if (i == done) {
          c.drawRoundRect(x - radius, 896, x + radius, 946, 12, 12, paint);
          paint.setColor(WHITE);
        }
        c.drawText("" + number(i), x, 921 + font * .35f, paint);
      }
      c.restore();
    }
  }
}
