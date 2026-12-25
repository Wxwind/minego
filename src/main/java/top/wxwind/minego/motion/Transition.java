package top.wxwind.minego.motion;
public record Transition(Animation animation, int properties, Object match) {
    public static final int COLORS = 1, OPACITY = 2, RADIUS = 4, POSE = 8, POSITION = 16, SIZE = 32, BORDER = 64,
                            ALL_PAINT = COLORS | OPACITY | RADIUS | POSE | BORDER;
    public boolean includes(int property) {
        return ((properties == 0 ? ALL_PAINT : properties) & property) != 0;
    }
    public static Builder builder() {
        return new Builder();
    }
    public static final class Builder {
        private Animation animation = Animations.SMOOTH;
        private int properties;
        private Object match;
        public Builder animation(Animation value) {
            animation = value;
            return this;
        }
        public Builder colors() {
            properties |= COLORS;
            return this;
        }
        public Builder opacity() {
            properties |= OPACITY;
            return this;
        }
        public Builder radius() {
            properties |= RADIUS;
            return this;
        }
        public Builder pose() {
            properties |= POSE;
            return this;
        }
        public Builder position() {
            properties |= POSITION;
            return this;
        }
        public Builder size() {
            properties |= SIZE;
            return this;
        }
        public Builder border() {
            properties |= BORDER;
            return this;
        }
        public Builder match(Object value) {
            match = value;
            return this;
        }
        public Transition build() {
            return new Transition(animation, properties, match);
        }
    }
}
