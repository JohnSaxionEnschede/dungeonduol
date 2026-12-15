package nl.saxion.game.yourgamename;

public class AnimationClip {
    public static final float NO_RELEASE = Float.POSITIVE_INFINITY;

    String spritesheet;
    int frameCount;
    float frameDuration;
    boolean loops;
    float releaseTime;
    String label;

    // hi

    public AnimationClip(String spritesheet, int frameCount, float frameDuration, boolean loops,
                         float releaseTime, String label) {
        this.spritesheet = spritesheet;
        this.frameCount = frameCount;
        this.frameDuration = frameDuration;
        this.loops = loops;
        this.releaseTime = releaseTime;
        this.label = label;
    }

    public float getTotalDuration() {
        return frameCount * frameDuration;
    }
}
