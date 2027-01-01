package top.wxwind.minego.style;

/** Unset color channels inherit. Explicit transparent ARGB remains transparent. */
public record ScrollbarStyle(float trackWidth, float thumbWidth, float radius, boolean square, boolean flush,
                             float minLength, float maxLengthRatio, Integer track, Integer thumb,
                             Integer hover, Integer active) {
    private static final ScrollbarStyle EMPTY = new ScrollbarStyle(0, 0, 0, false, false, 0, 0, null, null, null, null);
    public static ScrollbarStyle defaults() { return EMPTY; }

    public ScrollbarStyle {
        if (!Float.isFinite(trackWidth + thumbWidth + radius + minLength + maxLengthRatio))
            throw new IllegalArgumentException("Non-finite scrollbar metric");
    }

    public ScrollbarStyle trackWidth(float value) {
        return new ScrollbarStyle(value, thumbWidth, radius, square, flush, minLength,
                maxLengthRatio, track, thumb, hover, active);
    }
    public ScrollbarStyle thumbWidth(float value) {
        return new ScrollbarStyle(trackWidth, value, radius, square, flush, minLength,
                maxLengthRatio, track, thumb, hover, active);
    }
    public ScrollbarStyle radius(float value) {
        return new ScrollbarStyle(trackWidth, thumbWidth, value, square, flush, minLength,
                maxLengthRatio, track, thumb, hover, active);
    }
    public ScrollbarStyle square(boolean value) {
        return new ScrollbarStyle(trackWidth, thumbWidth, radius, value, flush, minLength,
                maxLengthRatio, track, thumb, hover, active);
    }
    public ScrollbarStyle flush(boolean value) {
        return new ScrollbarStyle(trackWidth, thumbWidth, radius, square, value, minLength,
                maxLengthRatio, track, thumb, hover, active);
    }
    public ScrollbarStyle minLength(float value) {
        return new ScrollbarStyle(trackWidth, thumbWidth, radius, square, flush, value,
                maxLengthRatio, track, thumb, hover, active);
    }
    public ScrollbarStyle maxLengthRatio(float value) {
        return new ScrollbarStyle(trackWidth, thumbWidth, radius, square, flush, minLength,
                value, track, thumb, hover, active);
    }
    public ScrollbarStyle track(int value) {
        return new ScrollbarStyle(trackWidth, thumbWidth, radius, square, flush, minLength,
                maxLengthRatio, value, thumb, hover, active);
    }
    public ScrollbarStyle thumb(int value) {
        return new ScrollbarStyle(trackWidth, thumbWidth, radius, square, flush, minLength,
                maxLengthRatio, track, value, hover, active);
    }
    public ScrollbarStyle hover(int value) {
        return new ScrollbarStyle(trackWidth, thumbWidth, radius, square, flush, minLength,
                maxLengthRatio, track, thumb, value, active);
    }
    public ScrollbarStyle active(int value) {
        return new ScrollbarStyle(trackWidth, thumbWidth, radius, square, flush, minLength,
                maxLengthRatio, track, thumb, hover, value);
    }

    public ScrollbarStyle resolve(Theme theme) {
        ScrollbarStyle base = theme.scrollbarStyle();
        float w = thumbWidth > 0 ? thumbWidth : base.thumbWidth > 0 ? base.thumbWidth : theme.scrollbarWidth();
        float area = trackWidth > 0 ? trackWidth : base.trackWidth > 0 ? base.trackWidth : w + 6;
        w = Math.min(w, area);
        boolean sharp = radius == 0 && (square || base.square);
        float r = radius != 0 ? radius : square ? 0 : base.radius;
        float min = minLength > 0 ? minLength : base.minLength > 0 ? base.minLength : 24;
        float cap = maxLengthRatio > 0 ? maxLengthRatio : base.maxLengthRatio;
        int color = thumb != null ? thumb : base.thumb != null ? base.thumb : theme.scrollbar();
        return new ScrollbarStyle(area, w, r > 0 ? r : sharp ? 0 : w / 2, sharp, flush || base.flush,
                min, Math.clamp(cap, 0, 1), track != null ? track : base.track, color,
                hover != null ? hover : base.hover != null ? base.hover : color,
                active != null ? active : base.active != null ? base.active : color);
    }
}
