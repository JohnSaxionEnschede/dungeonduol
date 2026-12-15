package nl.saxion.game.yourgamename;

public class Cooldown {
    float duration;
    float timeLeft = 0;

    public Cooldown(float duration) {
        this.duration = duration;
    }

    // Start van de cooldown hi
    public void start() {
        timeLeft = duration;
    }

    // Update de cooldown
    public void update(float delta) {
        if (timeLeft > 0) {
            timeLeft = Math.max(0f, timeLeft - delta);
        }
    }

    public void reset() {
        timeLeft = 0f;
    }

    // Klaar met de cooldown
    public boolean isReady() {
        return timeLeft <= 0;
    }
}
