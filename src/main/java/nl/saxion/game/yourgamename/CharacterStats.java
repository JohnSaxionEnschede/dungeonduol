package nl.saxion.game.yourgamename;

public class CharacterStats {
    String characterType;
    boolean canBlock;
    float blockCd;
    float dashCd;
    float ability1Cooldown;
    float ability2Cooldown;
    float lightAttackCd;
    float heavyAttackCd;

    public CharacterStats(String characterType) {
        this.characterType = characterType;

        if (characterType.equals("knight")) {
            canBlock = true;
            blockCd = 1f;
            dashCd = 1.5f;
            lightAttackCd = 1.5f;
            heavyAttackCd = 1.5f;
            ability1Cooldown = 5f;
            ability2Cooldown = 5f;
        } else if (characterType.equals("archer")) {
            canBlock = false;
            dashCd = 0.8f;
            lightAttackCd = 1f;
            heavyAttackCd = 1.5f;
            ability1Cooldown = 4f;
            ability2Cooldown = 4f;
        } else {
            throw new IllegalArgumentException("Unknown character type: " + characterType);
        }
    }
}

