package nl.saxion.game.yourgamename;

public class ArcherAnimator {
    public enum State {
        IDLE("archerIdle", 6, 0.13f, true, Float.POSITIVE_INFINITY, "Idle"),
        WALKING("archerWalk", 8, 0.09f, true, Float.POSITIVE_INFINITY, "Walking"),
        LIGHT_ATTACK("archerLightAttack", 9, 0.075f, false, 0.45f, "Light attack"),
        HEAVY_ATTACK("archerHeavyAttack", 12, 0.09f, false, 0.81f, "Heavy attack"),
        HURT("archerHurt", 4, 0.12f, false, Float.POSITIVE_INFINITY, "Hurt"),
        DEATH("archerDeath", 4, 0.18f, false, Float.POSITIVE_INFINITY, "Death"),
        ABILITY_1("archerHeavyAttack", 12, 0.075f, false, 0.675f, "Ability 1 - Piercing shot");

        private final String spritesheet;
        private final int frameCount;
        private final float frameDuration;
        private final boolean loops;
        private final float arrowReleaseTime;
        private final String label;

        State(String spritesheet, int frameCount, float frameDuration, boolean loops,
              float arrowReleaseTime, String label) {
            this.spritesheet = spritesheet;
            this.frameCount = frameCount;
            this.frameDuration = frameDuration;
            this.loops = loops;
            this.arrowReleaseTime = arrowReleaseTime;
            this.label = label;
        }
    }

    private State state = State.IDLE;
    private float animationTime;
    private int frame;
    private boolean arrowReleased;

    public String getSpritesheet() {
        return state.spritesheet;
    }

    public int getFrame() {
        return frame;
    }

    public String getLabel() {
        return state.label;
    }

    public boolean isState(State expectedState) {
        return state == expectedState;
    }

    public boolean isFinished() {
        return !state.loops && animationTime >= state.frameCount * state.frameDuration;
    }

    public void setState(State nextState) {
        if (state != nextState) {
            state = nextState;
            animationTime = 0f;
            frame = 0;
            arrowReleased = false;
        }
    }

    public boolean update(float delta) {
        animationTime += delta;
        boolean releaseArrow = !arrowReleased && animationTime >= state.arrowReleaseTime;
        if (releaseArrow) {
            arrowReleased = true;
        }

        float totalDuration = state.frameCount * state.frameDuration;
        if (state.loops) {
            frame = (int) (animationTime / state.frameDuration) % state.frameCount;
        } else {
            frame = Math.min((int) (animationTime / state.frameDuration), state.frameCount - 1);
            if (animationTime >= totalDuration && state != State.DEATH) {
                setState(State.IDLE);
            }
        }
        return releaseArrow;
    }
}
