package nl.saxion.game.yourgamename;

/** De vaste grond van een level (vloer, trappen, plateaus, kuilen). */
public interface Terrain {
    /** Hoogste stuk grond tussen left en right (de bovenkant, waar voeten op staan). */
    float groundHeight(float left, float right);

    /** Een helemaal vlakke vloer. */
    static Terrain flat(float groundY) {
        return (left, right) -> groundY;
    }
}
