package top.wxwind.minego.motion;

import top.wxwind.minego.reactive.Readable;
import top.wxwind.minego.runtime.Disposable;

import java.util.List;

public final class Keyframes implements Readable<Float>, AnimationTask, Disposable {
    public record Options(int repeat,boolean alternate,long delayNanos,long repeatDelayNanos,boolean nonMotion) {
        public Options {
            if (repeat< -1 || delayNanos<0 || repeatDelayNanos<0) throw new IllegalArgumentException("Invalid playback");
        }
        public static final Options ONCE=new Options(0,false,0,0,false);
    }
    static final class Sequence {
        final List<Keyframe> frames;
        final Options options;
        final long start,duration,period;
        final float from,goal;
        boolean done;
        Sequence(List<Keyframe> input,Options options,long now,float from) {
            frames=List.copyOf(input);
            if (frames.size()<2 || frames.getFirst().atNanos()!=0)
                throw new IllegalArgumentException("Expected two or more keyframes starting at zero");
            long previous=-1;
            for (var frame:frames) {
                if (!Float.isFinite(frame.value()) || frame.atNanos()<=previous)
                    throw new IllegalArgumentException("Expected finite values and strictly increasing times");
                previous=frame.atNanos();
            }
            this.options=options;
            this.from=from;
            start=Math.addExact(now,options.delayNanos);
            duration=previous;
            period=Math.addExact(duration,options.repeatDelayNanos);
            goal=options.alternate && options.repeat>0 && (options.repeat&1)==1?
                    frames.getFirst().value():frames.getLast().value();
        }
        boolean instant(MotionPreference preference) {
            return preference==MotionPreference.DISABLED || !options.nonMotion && preference==MotionPreference.REDUCED;
        }
        float sample(long now) {
            if (now<start) return from;
            long elapsed=now-start,cycle=elapsed/period,at=Math.min(duration,elapsed%period);
            if (options.repeat>=0 && (cycle>options.repeat || cycle==options.repeat && at>=duration)) {
                done=true;
                return goal;
            }
            if (options.alternate && (cycle&1)==1) at=duration-at;
            for (int i=1;i<frames.size();i++) {
                Keyframe b=frames.get(i);
                if (at>b.atNanos()) continue;
                Keyframe a=frames.get(i-1);
                float left=i==1 && cycle==0?from:a.value();
                float t=(float)(at-a.atNanos())/(b.atNanos()-a.atNanos());
                return left+(b.value()-left)*(b.easing()==null?t:b.easing().apply(t));
            }
            return goal;
        }
    }
    private final AnimatedFloat value;
    public Keyframes(List<Keyframe> frames,boolean repeat,boolean alternate) {
        this(frames,new Options(repeat?-1:0,alternate,0,0,false));
    }
    public Keyframes(List<Keyframe> frames,int repeat,boolean alternate,long delay,boolean nonMotion) {
        this(frames,new Options(repeat,alternate,delay,0,nonMotion));
    }
    public Keyframes(List<Keyframe> frames,Options options) {
        if (frames.isEmpty()) throw new IllegalArgumentException("Missing keyframes");
        value=new AnimatedFloat(frames.getFirst().value(),Animations.SMOOTH);
        value.play(frames,options);
    }
    @Override public boolean step(long now,float dt) { return !closed() && !value.settled().peek() && value.step(now,dt); }
    @Override public Float get() { return value.get(); }
    @Override public Float peek() { return value.peek(); }
    @Override public boolean closed() { return value.closed(); }
    @Override public void close() { value.close(); }
}
