package io.github.luppole.minesweeper;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Bundle;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;
import androidx.customview.widget.ExploreByTouchHelper;

import java.util.Collection;
import java.util.List;

/** Draws the board with the tile pictures, and turns touches into cells. */
public final class BoardView extends View {
    interface Listener {
        void onTap(int cell);

        void onHold(int cell);
    }

    private static final int[] NUMBERS = {R.drawable.open_0, R.drawable.open_1, R.drawable.open_2,
            R.drawable.open_3, R.drawable.open_4, R.drawable.open_5, R.drawable.open_6, R.drawable.open_7,
            R.drawable.open_8};

    private final Bitmap[] numbers = new Bitmap[NUMBERS.length];
    private final Bitmap hidden = picture(R.drawable.hidden);
    private final Bitmap flag = picture(R.drawable.flag);
    private final Bitmap mine = picture(R.drawable.mine);
    private final Paint pixels = new Paint();
    private final Paint paint = new Paint();
    private final Rect place = new Rect();
    private final GestureDetector touches;
    private final Cells cells = new Cells();
    private Board board;
    private Listener listener;
    private boolean showMines;
    private Solver.Step hint;
    private Collection<Integer> marked = List.of();
    /** The board lies on its side when that makes the tiles larger. */
    private boolean turned;
    private int size;
    private int left;
    private int top;

    public BoardView(Context context, AttributeSet attributes) {
        super(context, attributes);
        for (int i = 0; i < NUMBERS.length; i++) numbers[i] = picture(NUMBERS[i]);
        pixels.setFilterBitmap(true);
        touches = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(@NonNull MotionEvent event) {
                return true;
            }

            @Override
            public boolean onSingleTapUp(@NonNull MotionEvent event) {
                int cell = cellAt(event.getX(), event.getY());
                if (cell >= 0) listener.onTap(cell);
                return true;
            }

            @Override
            public void onLongPress(@NonNull MotionEvent event) {
                int cell = cellAt(event.getX(), event.getY());
                if (cell >= 0) listener.onHold(cell);
            }
        });
        ViewCompat.setAccessibilityDelegate(this, cells);
        setFocusable(true);
    }

    private Bitmap picture(int id) {
        return BitmapFactory.decodeResource(getResources(), id);
    }

    void show(Board board, Listener listener) {
        this.board = board;
        this.listener = listener;
        hint = null;
        marked = List.of();
        showMines = false;
        setContentDescription(getContext().getString(R.string.board, board.level.rows, board.level.columns));
        measureTiles();
        changed();
    }

    void changed() {
        invalidate();
        cells.invalidateRoot();
    }

    void showMines(boolean show) {
        showMines = show;
        changed();
    }

    void showHint(Solver.Step step) {
        hint = step;
        changed();
    }

    /** Puts a frame around some cells. */
    void showMarked(Collection<Integer> cells) {
        marked = cells;
        changed();
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        measureTiles();
    }

    private void measureTiles() {
        if (board == null || getWidth() == 0) return;
        int columns = board.level.columns;
        int rows = board.level.rows;
        int upright = Math.min(getWidth() / columns, getHeight() / rows);
        int lying = Math.min(getWidth() / rows, getHeight() / columns);
        turned = lying > upright;
        // Very large tiles look odd on tablets.
        size = Math.min(Math.max(upright, lying), Math.round(72 * getResources().getDisplayMetrics().density));
        left = (getWidth() - size * (turned ? rows : columns)) / 2;
        top = (getHeight() - size * (turned ? columns : rows)) / 2;
    }

    private void locate(int cell, Rect out) {
        int row = cell / board.level.columns;
        int column = cell % board.level.columns;
        int x = left + size * (turned ? row : column);
        int y = top + size * (turned ? column : row);
        out.set(x, y, x + size, y + size);
    }

    /** The cell at a point of this view, or -1 outside of the board. */
    int cellAt(float x, float y) {
        int across = (int) Math.floor((x - left) / size);
        int down = (int) Math.floor((y - top) / size);
        int row = turned ? across : down;
        int column = turned ? down : across;
        if (row < 0 || column < 0 || row >= board.level.rows || column >= board.level.columns) return -1;
        return row * board.level.columns + column;
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (board == null) return;
        boolean lost = board.state() == Board.State.LOST;
        for (int cell = 0; cell < board.level.cells(); cell++) {
            locate(cell, place);
            boolean bare = board.isMine(cell) && (lost || showMines || board.isOpen(cell));
            canvas.drawBitmap(picture(cell, bare), null, place, pixels);
            if (cell == board.exploded()) tint(canvas, 0x80D22B1F);
            else if (lost && board.isFlagged(cell) && !board.isMine(cell)) cross(canvas);
            if (hint != null && hint.safe().contains(cell)) tint(canvas, 0x8043B35A);
            if (hint != null && hint.because().contains(cell)) tint(canvas, 0x66E8B62D);
            if (marked.contains(cell) || cells.getKeyboardFocusedVirtualViewId() == cell) frame(canvas);
        }
    }

    private Bitmap picture(int cell, boolean bare) {
        if (board.isFlagged(cell) && !showMines) return flag;
        if (bare) return mine;
        return board.isOpen(cell) ? numbers[board.number(cell)] : hidden;
    }

    private void tint(Canvas canvas, int color) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        canvas.drawRect(place, paint);
    }

    /** A flag on a tile without a mine. */
    private void cross(Canvas canvas) {
        paint.setColor(getContext().getColor(R.color.ink));
        paint.setStrokeWidth(size / 10f);
        int in = size / 5;
        canvas.drawLine(place.left + in, place.top + in, place.right - in, place.bottom - in, paint);
        canvas.drawLine(place.right - in, place.top + in, place.left + in, place.bottom - in, paint);
    }

    private void frame(Canvas canvas) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(size / 10f);
        paint.setColor(getContext().getColor(R.color.gold));
        canvas.drawRect(place.left + size / 20f, place.top + size / 20f, place.right - size / 20f,
                place.bottom - size / 20f, paint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_UP) performClick();
        return touches.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        // The tap itself needs a cell, so the gesture detector takes care of it.
        return super.performClick();
    }

    @Override
    public boolean dispatchHoverEvent(MotionEvent event) {
        return cells.dispatchHoverEvent(event) || super.dispatchHoverEvent(event);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int cell = cells.getKeyboardFocusedVirtualViewId();
        if (event.getKeyCode() == KeyEvent.KEYCODE_F && cell >= 0) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) listener.onHold(cell);
            return true;
        }
        return cells.dispatchKeyEvent(event) || super.dispatchKeyEvent(event);
    }

    @Override
    protected void onFocusChanged(boolean gained, int direction, Rect from) {
        super.onFocusChanged(gained, direction, from);
        cells.onFocusChanged(gained, direction, from);
    }

    String describe(int cell) {
        Context context = getContext();
        String what;
        if (board.isFlagged(cell)) what = context.getString(R.string.cell_flag);
        else if (board.isMine(cell) && (board.isOpen(cell) || board.state() == Board.State.LOST)) {
            what = context.getString(R.string.cell_mine);
        } else if (!board.isOpen(cell)) what = context.getString(R.string.cell_hidden);
        else if (board.number(cell) == 0) what = context.getString(R.string.cell_empty);
        else what = context.getString(R.string.cell_mines, board.number(cell));
        return context.getString(R.string.cell, cell / board.level.columns + 1, cell % board.level.columns + 1, what);
    }

    /** Lets screen readers and keyboards reach every cell. */
    private final class Cells extends ExploreByTouchHelper {
        Cells() {
            super(BoardView.this);
        }

        @Override
        protected int getVirtualViewAt(float x, float y) {
            int cell = board == null ? -1 : cellAt(x, y);
            return cell < 0 ? HOST_ID : cell;
        }

        @Override
        protected void getVisibleVirtualViews(List<Integer> ids) {
            if (board == null) return;
            for (int cell = 0; cell < board.level.cells(); cell++) ids.add(cell);
        }

        @Override
        protected void onPopulateNodeForVirtualView(int cell, @NonNull AccessibilityNodeInfoCompat node) {
            Rect bounds = new Rect();
            locate(cell, bounds);
            node.setBoundsInParent(bounds);
            node.setContentDescription(describe(cell));
            node.addAction(AccessibilityNodeInfoCompat.ACTION_CLICK);
            node.addAction(AccessibilityNodeInfoCompat.ACTION_LONG_CLICK);
        }

        @Override
        protected boolean onPerformActionForVirtualView(int cell, int action, Bundle arguments) {
            if (action == AccessibilityNodeInfoCompat.ACTION_CLICK) listener.onTap(cell);
            else if (action == AccessibilityNodeInfoCompat.ACTION_LONG_CLICK) listener.onHold(cell);
            else return false;
            return true;
        }

        @Override
        protected void onVirtualViewKeyboardFocusChanged(int cell, boolean focused) {
            invalidate();
        }
    }
}
