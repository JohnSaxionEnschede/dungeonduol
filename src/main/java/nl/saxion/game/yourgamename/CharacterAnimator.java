package nl.saxion.game.yourgamename;

import java.util.HashMap;
import java.util.Map;

public class CharacterAnimator {
    public enum State {
        IDLE, WALKING, LIGHT_ATTACK, HEAVY_ATTACK, BLOCK, HURT, DEATH, ABILITY_1, ABILITY_2, DASH
    }

    private final Map<State, AnimationClip> clips = new HashMap<>();

    private State state = State.IDLE;
    private float animationTime;
    private int frame;
    private boolean arrowReleased;

    // hi

    public CharacterAnimator(String characterType) {
        if (characterType.equals("archer")) {
            addClip(State.IDLE, new AnimationClip("archerIdle", 6, 0.13f, true, AnimationClip.NO_RELEASE, "Idle"));
            addClip(State.WALKING, new AnimationClip("archerWalk", 8, 0.09f, true, AnimationClip.NO_RELEASE, "Walking"));
            addClip(State.LIGHT_ATTACK, new AnimationClip("archerLightAttack", 9, 0.075f, false, 0.45f, "Light attack"));
            addClip(State.HEAVY_ATTACK, new AnimationClip("archerHeavyAttack", 12, 0.09f, false, 0.81f, "Heavy attack"));
            addClip(State.DASH, new AnimationClip("archerDash", 8, 0.03f, false, AnimationClip.NO_RELEASE, "Dash"));
            addClip(State.HURT, new AnimationClip("archerHurt", 4, 0.12f, false, AnimationClip.NO_RELEASE, "Hurt"));
            addClip(State.DEATH, new AnimationClip("archerDeath", 4, 0.18f, false, AnimationClip.NO_RELEASE, "Death"));
            addClip(State.ABILITY_1, new AnimationClip("archerAbility1", 12, 0.075f, false, 0.6f, "Ability 1 - Piercing shot"));
            addClip(State.ABILITY_2, new AnimationClip("archerAbility2", 13, 0.075f, false, AnimationClip.NO_RELEASE, "Ability 2 - Arrow rain"));
        } else if (characterType.equals("knight")) {
            addClip(State.IDLE, new AnimationClip("knightIdle", 6, 0.13f, true, AnimationClip.NO_RELEASE, "Idle"));
            addClip(State.WALKING, new AnimationClip("knightWalk", 8, 0.09f, true, AnimationClip.NO_RELEASE, "Walking"));
            addClip(State.LIGHT_ATTACK, new AnimationClip("knightLightAttack", 7, 0.075f, false, AnimationClip.NO_RELEASE, "Light attack"));
            addClip(State.HEAVY_ATTACK, new AnimationClip("knightHeavyAttack", 10, 0.09f, false, AnimationClip.NO_RELEASE, "Heavy attack"));
            addClip(State.BLOCK, new AnimationClip("knightBlock", 4, 0.1f, false, AnimationClip.NO_RELEASE, "Block"));
            addClip(State.DASH, new AnimationClip("knightDash", 8, 0.03f, false, AnimationClip.NO_RELEASE, "Dash"));
            addClip(State.HURT, new AnimationClip("knightHurt", 4, 0.12f, false, AnimationClip.NO_RELEASE, "Hurt"));
            addClip(State.DEATH, new AnimationClip("knightDeath", 4, 0.18f, false, AnimationClip.NO_RELEASE, "Death"));
            addClip(State.ABILITY_1, new AnimationClip("knightAbility1", 11, 0.075f, false, AnimationClip.NO_RELEASE, "Ability 1 - Flame sword"));
            addClip(State.ABILITY_2, new AnimationClip("knightAbility2", 8, 0.075f, false, AnimationClip.NO_RELEASE, "Ability 2 - Shield bash"));
        } else {
            throw new IllegalArgumentException("Unknown character type: " + characterType);
        }
    }

    private void addClip(State state, AnimationClip clip) {
        clips.put(state, clip);
    }

    public String getSpritesheet() {
        return clips.get(state).spritesheet;
    }

    public int getFrame() {
        return frame;
    }

    public String getLabel() {
        return clips.get(state).label;
    }

    public boolean isState(State expectedState) {
        return state == expectedState;
    }

    // Character dood
    public boolean isFinished() {
        AnimationClip clip = clips.get(state);
        return !clip.loops && animationTime >= clip.getTotalDuration();
    }

    // Dood animatie behouden ipv terug naar idle
    private boolean holdsLastFrame() {
        return state == State.DEATH || state == State.BLOCK;
    }

    public void setState(State nextState) {
        if (!clips.containsKey(nextState)) {
            return;   // als character geen animatie heeft er voor
        }
        if (state != nextState) {
            state = nextState;
            animationTime = 0f;
            frame = 0;
            arrowReleased = false;
        }
    }

    public State getState() {
        return state;
    }

    public float getAnimationTime() {
        return animationTime;
    }

    // Multiplayer: neem de animatie over van de andere speler (geen overgangen, geen pijlen)
    public void applyNetworkState(State nextState, float time) {
        if (!clips.containsKey(nextState)) {
            return;
        }
        state = nextState;
        animationTime = time;
        AnimationClip clip = clips.get(state);
        if (clip.loops) {
            frame = (int) (animationTime / clip.frameDuration) % clip.frameCount;
        } else {
            frame = Math.min((int) (animationTime / clip.frameDuration), clip.frameCount - 1);
        }
    }

    public boolean update(float delta) {
        AnimationClip clip = clips.get(state);
        animationTime += delta;

        boolean releaseArrow = !arrowReleased && animationTime >= clip.releaseTime;
        if (releaseArrow) {
            arrowReleased = true;
        }

        if (clip.loops) {
            frame = (int) (animationTime / clip.frameDuration) % clip.frameCount;
        } else {
            frame = Math.min((int) (animationTime / clip.frameDuration), clip.frameCount - 1);
            if (animationTime >= clip.getTotalDuration() && !holdsLastFrame()) {
                setState(State.IDLE);
            }
        }
        return releaseArrow;
    }
}
