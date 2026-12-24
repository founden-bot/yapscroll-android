package cc.yapcam.yapscroll;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import java.io.InputStream;

/** Another app that films, for the tests and the store pictures: a package and a process of its own. In Java, since the app's own libraries are not here. */
public class OtherApp extends Activity {
    /** The presenter filling w by h, a fifth lower than in the footage, so the script lies above the eyes. The wall above goes on: the photo's
        first rows, stretched and upside down, so they end on its own first row and no edge shows. Used by the app's own pictures too. */
    static void presenter(Canvas c, Bitmap film, float w, float h) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        float scale = Math.max(w / film.getWidth(), h / film.getHeight()), fw = film.getWidth() * scale, left = (w - fw) / 2, down = h * 0.2f;
        c.save(); c.scale(1, -1, 0, (down + 1) / 2);
        c.drawBitmap(film, new Rect(0, 0, film.getWidth(), 40), new RectF(left, 0, left + fw, down + 1), paint); c.restore();
        c.drawBitmap(film, null, new RectF(left, down, left + fw, down + film.getHeight() * scale), paint);
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getAttributes().layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        final Bitmap film;
        try (InputStream in = getAssets().open("presenter.jpg")) { film = BitmapFactory.decodeStream(in); } catch (java.io.IOException e) { throw new RuntimeException(e); }
        setContentView(new View(this) {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            @Override protected void onDraw(Canvas c) {
                float w = getWidth(), h = getHeight(), dp = getResources().getDisplayMetrics().density;
                c.drawColor(0xFF000000);
                presenter(c, film, w, h);
                float x = w > h ? w - 64 * dp : w / 2, y = w > h ? h / 2 : h - 96 * dp;
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(5 * dp); paint.setColor(0xFFFFFFFF); c.drawCircle(x, y, 38 * dp, paint);
                paint.setStyle(Paint.Style.FILL); paint.setColor(0xFFFF3B30); c.drawRoundRect(x - 14 * dp, y - 14 * dp, x + 14 * dp, y + 14 * dp, 6 * dp, 6 * dp, paint);
            }
        });
    }
}
