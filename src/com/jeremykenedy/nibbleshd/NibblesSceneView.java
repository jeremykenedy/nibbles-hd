package com.jeremykenedy.nibbleshd;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.preference.PreferenceManager;
import android.view.Choreographer;
import android.view.View;
import java.util.Random;

/** Native resolution, continuously interpolated gameplay without scene overlays. */
public final class NibblesSceneView extends View implements Choreographer.FrameCallback {
  private static final int[][] COLORS = {
    {0xff73cfb2, 0xffedb66e, 0xffa5a3e1},
    {0xffefb956, 0xffd77c60, 0xffa5bd78},
    {0xff70b7d1, 0xff75c7b2, 0xffc8b99c},
    {0xffbe9cda, 0xffdb9ba4, 0xff83b9c7}
  };
  private final NibblesOptions options;
  private final NibblesGame game;
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Path ribbon = new Path();
  private final RectF rectangle = new RectF();
  private final float[] px, py;
  private final int[] colors;
  private final Shader[] ribbonShaders = new Shader[3];
  private final Shader[] headShaders = new Shader[3];
  private final Matrix headMatrix = new Matrix();
  private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
  private Shader background, surface, frame, foodShader;
  private Bitmap surfaceTexture, boardCache;
  private int cachedStage = -1;
  private boolean running;
  private long previousFrame;
  private float seconds, progress, endingAge, birthAge;
  private float cell, left, top, boardWidth, boardHeight;

  public NibblesSceneView(Context context) {
    super(context);
    SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
    String[] values = new String[NibblesOptions.SCHEMA.length];
    for (int i = 0; i < values.length; i++) {
      String[] spec = NibblesOptions.SCHEMA[i];
      values[i] = prefs.getString(spec[0], spec[2]);
    }
    Random random = new Random();
    options = new NibblesOptions(values, random, prefs.getBoolean("randomize_all", false));
    game =
        new NibblesGame(
            options.columns,
            options.rows,
            options.snakeCount,
            options.stage,
            random,
            options.progression,
            options.goal,
            options.maxTicks,
            options.growth,
            options.foodCount);
    colors = COLORS[options.palette];
    px = new float[options.columns * options.rows + 1];
    py = new float[px.length];
    setFocusable(false);
    setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  }

  public void start() {
    if (running) return;
    running = true;
    previousFrame = 0;
    Choreographer.getInstance().postFrameCallback(this);
  }

  public void stop() {
    running = false;
    Choreographer.getInstance().removeFrameCallback(this);
    previousFrame = 0;
  }

  public void release() {
    stop();
    surface = null;
    surfaceTexture = null;
    boardCache = null;
  }

  @Override
  protected void onDetachedFromWindow() {
    stop();
    super.onDetachedFromWindow();
  }

  @Override
  public void doFrame(long now) {
    if (!running) return;
    float delta = previousFrame == 0 ? 0 : Math.min(.05f, (now - previousFrame) * .000000001f);
    previousFrame = now;
    seconds += delta;
    birthAge += delta;
    if (game.ended) {
      endingAge += delta;
      if (endingAge > 1.5f) {
        game.reset();
        endingAge = 0;
        birthAge = 0;
        progress = 0;
      }
    } else {
      progress += delta * options.stepsPerSecond;
      while (progress >= 1 && !game.ended) {
        progress--;
        game.tick();
      }
    }
    invalidate();
    Choreographer.getInstance().postFrameCallback(this);
  }

  @Override
  protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
    cell = Math.min(width * .90f / options.columns, height * .83f / options.rows);
    boardWidth = cell * options.columns;
    boardHeight = cell * options.rows;
    left = (width - boardWidth) * .5f;
    top = (height - boardHeight) * .5f;
    background =
        new RadialGradient(
            width * .46f,
            height * .4f,
            width * .7f,
            new int[] {0xff233844, 0xff101b24, 0xff03080e},
            null,
            Shader.TileMode.CLAMP);
    int[][] surfaces = {
      {0xff334b57, 0xff142630},
      {0xff27333c, 0xff080f16},
      {0xffa4adb0, 0xff626f76},
      {0xff5e4232, 0xff251b17}
    };
    if (surfaceTexture == null) surfaceTexture = createSurface(surfaces[options.surface]);
    surface = new BitmapShader(surfaceTexture, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
    Matrix grain = new Matrix();
    grain.setScale((boardWidth + cell * 3) / 640, (boardHeight + cell * 3) / 360);
    grain.postTranslate(left - cell * 1.5f, top - cell * 1.5f);
    surface.setLocalMatrix(grain);
    frame =
        new LinearGradient(
            left,
            top,
            left + boardWidth * .12f,
            top + boardHeight,
            new int[] {0xff8b9b9f, 0xff465561, 0xff142330, 0xff647783},
            new float[] {0, .08f, .65f, 1},
            Shader.TileMode.CLAMP);
    foodShader =
        new RadialGradient(
            -.3f,
            -.35f,
            1.3f,
            new int[] {0xfffffff3, 0xffffe59d, 0xffd68e22, 0xff74400b},
            new float[] {0, .24f, .65f, 1},
            Shader.TileMode.CLAMP);
    boardCache = null;
    cachedStage = -1;
    for (int i = 0; i < ribbonShaders.length; i++) {
      ribbonShaders[i] =
          new LinearGradient(
              left,
              top,
              left + boardWidth,
              top + boardHeight,
              new int[] {lighten(colors[i], .15f), colors[i], darken(colors[i], .65f)},
              null,
              Shader.TileMode.CLAMP);
      headShaders[i] =
          new RadialGradient(
              -.28f,
              -.36f,
              1.3f,
              new int[] {
                lighten(colors[i], .9f),
                lighten(colors[i], .2f),
                darken(colors[i], .6f),
                darken(colors[i], .2f)
              },
              new float[] {0, .25f, .75f, 1},
              Shader.TileMode.CLAMP);
    }
  }

  private Bitmap createSurface(int[] colors) {
    int width = 640, height = 360;
    int[] pixels = new int[width * height];
    Random texture = new Random(402);
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        float n =
            noise(x * .011f, y * .011f) * .55f
                + noise(x * .04f, y * .04f) * .28f
                + noise(x * .15f, y * .15f) * .17f;
        float grain = .18f + n * .55f + texture.nextFloat() * .07f;
        if (options.surface == 3) {
          float line = (float) Math.sin(y * .24 + n * 7 + Math.sin(x * .005) * 1.2);
          grain = .25f + n * .35f + line * .12f;
        } else if (options.surface == 2) {
          float vein = (float) Math.sin(x * .018 + y * .024 + n * 4);
          grain = .7f - (float) Math.pow(Math.abs(vein), 28) * .3f + n * .1f;
        }
        float dx = (float) x / width - .25f, dy = (float) y / height - .1f;
        float light = .78f + .34f / (1 + (dx * dx + dy * dy) * 5);
        int r =
            Math.min(
                255,
                (int)
                    ((Color.red(colors[0]) * grain + Color.red(colors[1]) * (1 - grain)) * light));
        int g =
            Math.min(
                255,
                (int)
                    ((Color.green(colors[0]) * grain + Color.green(colors[1]) * (1 - grain))
                        * light));
        int b =
            Math.min(
                255,
                (int)
                    ((Color.blue(colors[0]) * grain + Color.blue(colors[1]) * (1 - grain))
                        * light));
        pixels[y * width + x] = Color.rgb(r, g, b);
      }
    }
    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888);
  }

  private static float noise(float x, float y) {
    int ix = (int) x, iy = (int) y;
    float fx = x - ix, fy = y - iy;
    fx = fx * fx * (3 - 2 * fx);
    fy = fy * fy * (3 - 2 * fy);
    float a = hash(ix, iy), b = hash(ix + 1, iy);
    float c = hash(ix, iy + 1), d = hash(ix + 1, iy + 1);
    return (a + (b - a) * fx) * (1 - fy) + (c + (d - c) * fx) * fy;
  }

  private static float hash(int x, int y) {
    int n = x * 374761393 + y * 668265263;
    n = (n ^ (n >>> 13)) * 1274126177;
    return ((n ^ (n >>> 16)) & 65535) / 65535f;
  }

  @Override
  protected void onDraw(Canvas canvas) {
    paint.setStyle(Paint.Style.FILL);
    paint.setShader(background);
    paint.setAlpha(255);
    canvas.drawRect(0, 0, getWidth(), getHeight(), paint);
    paint.setShader(null);
    if (cell <= 0) return;
    canvas.save();
    if (boardCache == null || cachedStage != game.stage) {
      if (boardCache == null)
        boardCache = Bitmap.createBitmap(getWidth(), getHeight(), Bitmap.Config.ARGB_8888);
      Canvas cached = new Canvas(boardCache);
      cached.drawColor(Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR);
      drawTable(cached);
      cachedStage = game.stage;
    }
    canvas.drawBitmap(boardCache, 0, 0, bitmapPaint);
    float visibility = Math.min(1, birthAge / .65f);
    if (game.ended) visibility *= Math.max(0, 1 - endingAge / 1.3f);
    drawFood(canvas, visibility);
    for (int i = 0; i < game.snakes.size(); i++) drawSnake(canvas, i, visibility);
    if (game.ended && options.effects > 0) drawCollision(canvas);
    canvas.restore();
    if (options.brightness < 1) {
      paint.setStyle(Paint.Style.FILL);
      paint.setColor(Color.BLACK);
      paint.setAlpha((int) ((1 - options.brightness) * 255));
      canvas.drawRect(0, 0, getWidth(), getHeight(), paint);
    }
  }

  private void drawTable(Canvas canvas) {
    paint.setStyle(Paint.Style.FILL);
    paint.setAlpha(255);
    rectangle.set(
        left - cell * 1.1f,
        top - cell * .9f,
        left + boardWidth + cell * 1.1f,
        top + boardHeight + cell * 1.3f);
    paint.setColor(0xc0000308);
    canvas.drawRoundRect(rectangle, cell * 1.5f, cell * 1.5f, paint);
    rectangle.offset(0, -cell * .3f);
    paint.setShader(frame);
    canvas.drawRoundRect(rectangle, cell * 1.4f, cell * 1.4f, paint);
    paint.setShader(null);
    rectangle.inset(cell * .11f, cell * .11f);
    paint.setColor(0xff030a10);
    canvas.drawRoundRect(rectangle, cell * 1.3f, cell * 1.3f, paint);
    rectangle.set(
        left - cell * .7f,
        top - cell * .7f,
        left + boardWidth + cell * .7f,
        top + boardHeight + cell * .7f);
    paint.setShader(surface);
    canvas.drawRoundRect(rectangle, cell * 1.2f, cell * 1.2f, paint);
    paint.setShader(null);
    paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeWidth(cell * .035f);
    paint.setColor(0xff728c98);
    canvas.drawRoundRect(rectangle, cell * 1.2f, cell * 1.2f, paint);
    paint.setStyle(Paint.Style.FILL);
    for (int y = 0; y < game.rows; y++) {
      for (int x = 0; x < game.columns; x++) {
        if (game.walls[game.cell(x, y)]) continue;
        if (options.grid == 0) continue;
        paint.setColor(0xffa4c2cc);
        paint.setAlpha(options.grid == 1 ? 38 : 15);
        if (options.grid == 1) canvas.drawCircle(cx(x), cy(y), cell * .035f, paint);
        else {
          paint.setStrokeWidth(cell * .018f);
          canvas.drawLine(
              cx(x) - cell / 2, cy(y) - cell / 2, cx(x) + cell / 2, cy(y) - cell / 2, paint);
          canvas.drawLine(
              cx(x) - cell / 2, cy(y) - cell / 2, cx(x) - cell / 2, cy(y) + cell / 2, paint);
        }
      }
    }
    paint.setAlpha(255);
    for (int y = 0; y < game.rows; y++) {
      for (int x = 0; x < game.columns; x++) {
        if (!game.walls[game.cell(x, y)]) continue;
        int start = x;
        while (x + 1 < game.columns && game.walls[game.cell(x + 1, y)]) x++;
        drawIsland(canvas, start, y, x - start + 1, 1);
      }
    }
    if (options.effects > 0) {
      for (int i = 0; i < 24; i++) {
        float x = left + ((i * .618034f) % 1) * boardWidth;
        float y = top + ((i * .414214f) % 1) * boardHeight;
        paint.setColor(0xffa9c7ce);
        paint.setAlpha(12);
        canvas.drawCircle(x, y, cell * .025f, paint);
      }
    }
  }

  private void drawIsland(Canvas canvas, int x, int y, int width, int height) {
    float inset = cell * .13f;
    rectangle.set(
        left + x * cell + inset,
        top + y * cell + inset + cell * .1f,
        left + (x + width) * cell - inset,
        top + (y + height) * cell - inset + cell * .1f);
    paint.setStyle(Paint.Style.FILL);
    paint.setColor(0xff101f29);
    paint.setAlpha(255);
    canvas.drawRoundRect(rectangle, cell * .36f, cell * .36f, paint);
    rectangle.offset(0, -cell * .1f);
    paint.setShader(frame);
    canvas.drawRoundRect(rectangle, cell * .36f, cell * .36f, paint);
    paint.setShader(null);
    rectangle.inset(cell * .07f, cell * .07f);
    paint.setColor(0xff607784);
    paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeWidth(cell * .035f);
    canvas.drawRoundRect(rectangle, cell * .3f, cell * .3f, paint);
    paint.setStyle(Paint.Style.FILL);
  }

  private void drawFood(Canvas canvas, float visibility) {
    for (int i = 0; i < game.food.size(); i++) {
      int food = game.food.get(i);
      float x = cx(food % game.columns), y = cy(food / game.columns);
      float pulse = 1 + .08f * (float) Math.sin(seconds * 2.7f + food);
      paint.setStyle(Paint.Style.FILL);
      if (options.effects > 0) {
        paint.setColor(0xffffdf9e);
        paint.setAlpha((int) (8 * visibility));
        canvas.drawCircle(x, y, cell * .9f * pulse, paint);
        paint.setAlpha((int) (19 * visibility));
        canvas.drawCircle(x, y, cell * .62f * pulse, paint);
      }
      canvas.save();
      canvas.translate(x, y);
      canvas.scale(cell * .42f, cell * .42f);
      paint.setColor(0xcc000408);
      paint.setAlpha((int) (140 * visibility));
      canvas.drawCircle(.12f, .25f, 1.05f, paint);
      paint.setShader(foodShader);
      paint.setAlpha((int) (255 * visibility));
      canvas.drawCircle(0, 0, pulse, paint);
      paint.setShader(null);
      canvas.restore();
      if (options.effects == 2) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(cell * .025f);
        paint.setColor(0xffffe3a6);
        paint.setAlpha((int) (55 * visibility));
        canvas.drawCircle(x, y, cell * (.53f + .09f * pulse), paint);
      }
    }
  }

  private void drawSnake(Canvas canvas, int index, float visibility) {
    NibblesGame.Snake snake = game.snakes.get(index);
    int length = snake.body.size();
    float fraction = game.ended ? 1 : progress;
    // Keep bends anchored to board cells. Only head and departing tail interpolate.
    int head = snake.body.get(0), previousHead = snake.previous.get(0);
    px[0] =
        cx(
            previousHead % game.columns
                + (head % game.columns - previousHead % game.columns) * fraction);
    py[0] =
        cy(
            previousHead / game.columns
                + (head / game.columns - previousHead / game.columns) * fraction);
    ribbon.reset();
    ribbon.moveTo(px[0], py[0]);
    for (int i = 1; i < length; i++) {
      int current = snake.body.get(i);
      px[i] = cx(current % game.columns);
      py[i] = cy(current / game.columns);
      ribbon.lineTo(px[i], py[i]);
    }
    if (snake.body.size() == snake.previous.size()) {
      int oldTail = snake.previous.get(length - 1);
      int newTail = snake.body.get(length - 1);
      float tx =
          cx(oldTail % game.columns + (newTail % game.columns - oldTail % game.columns) * fraction);
      float ty =
          cy(oldTail / game.columns + (newTail / game.columns - oldTail / game.columns) * fraction);
      ribbon.lineTo(tx, ty);
    }
    paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeJoin(Paint.Join.ROUND);
    paint.setStrokeCap(Paint.Cap.ROUND);
    canvas.save();
    canvas.translate(cell * .04f, cell * .23f);
    for (int layer = 0; layer < 3; layer++) {
      paint.setStrokeWidth(cell * (1.05f - layer * .12f));
      paint.setColor(0xff000509);
      paint.setAlpha((int) ((25 + layer * 35) * visibility));
      canvas.drawPath(ribbon, paint);
    }
    canvas.restore();
    paint.setAlpha((int) (255 * visibility));
    paint.setColor(darken(colors[index], .22f));
    paint.setStrokeWidth(cell * .86f);
    canvas.drawPath(ribbon, paint);
    for (int band = 0; band < 8; band++) {
      float n = band / 7f;
      float width = .8f - n * .55f;
      float light = .48f + .5f * (float) Math.sin(n * Math.PI * .78);
      if (options.material == 1) light = .3f + .7f * Math.abs((float) Math.sin(n * 7.5));
      paint.setColor(darken(colors[index], light));
      paint.setAlpha((int) (255 * visibility));
      paint.setStrokeWidth(cell * width);
      canvas.drawPath(ribbon, paint);
    }
    canvas.save();
    canvas.translate(-cell * .075f, -cell * .12f);
    paint.setColor(options.material == 1 ? 0xffeff9ff : lighten(colors[index], .66f));
    paint.setAlpha((int) ((options.material == 2 ? 200 : 155) * visibility));
    paint.setStrokeWidth(cell * (options.material == 1 ? .11f : .15f));
    canvas.drawPath(ribbon, paint);
    canvas.restore();
    if (options.material == 2) {
      paint.setColor(lighten(colors[index], .9f));
      paint.setAlpha((int) (175 * visibility));
      paint.setStrokeWidth(cell * .035f);
      canvas.drawPath(ribbon, paint);
    }
    // A lit head makes travel direction readable at TV viewing distance.
    float dx = NibblesGame.DX[snake.direction], dy = NibblesGame.DY[snake.direction];
    paint.setStyle(Paint.Style.FILL);
    headMatrix.reset();
    headMatrix.setScale(cell * .5f, cell * .5f);
    headMatrix.postTranslate(px[0], py[0]);
    headShaders[index].setLocalMatrix(headMatrix);
    paint.setShader(headShaders[index]);
    paint.setAlpha((int) (255 * visibility));
    canvas.drawCircle(px[0], py[0], cell * .5f, paint);
    paint.setShader(null);
    for (int side = -1; side <= 1; side += 2) {
      float ex = px[0] + dx * cell * .19f - dy * side * cell * .23f;
      float ey = py[0] + dy * cell * .19f + dx * side * cell * .23f;
      paint.setColor(0xff061019);
      canvas.drawCircle(ex, ey, cell * .09f, paint);
      paint.setColor(0xffe8f2dd);
      canvas.drawCircle(ex - cell * .02f, ey - cell * .035f, cell * .028f, paint);
    }
  }

  private void drawCollision(Canvas canvas) {
    for (int i = 0; i < game.snakes.size(); i++) {
      NibblesGame.Snake snake = game.snakes.get(i);
      if (!snake.collided) continue;
      int head = snake.body.get(0);
      float alpha = Math.max(0, 1 - endingAge);
      paint.setStyle(Paint.Style.STROKE);
      paint.setStrokeWidth(cell * .05f);
      paint.setColor(colors[i]);
      paint.setAlpha((int) (140 * alpha));
      canvas.drawCircle(
          cx(head % game.columns), cy(head / game.columns), cell * (.6f + endingAge * 3), paint);
    }
  }

  private float cx(float x) {
    return left + (x + .5f) * cell;
  }

  private float cy(float y) {
    return top + (y + .5f) * cell;
  }

  private static int darken(int color, float factor) {
    return Color.rgb(
        (int) (Color.red(color) * factor),
        (int) (Color.green(color) * factor),
        (int) (Color.blue(color) * factor));
  }

  private static int lighten(int color, float factor) {
    return Color.rgb(
        (int) (Color.red(color) + (255 - Color.red(color)) * factor),
        (int) (Color.green(color) + (255 - Color.green(color)) * factor),
        (int) (Color.blue(color) + (255 - Color.blue(color)) * factor));
  }
}
