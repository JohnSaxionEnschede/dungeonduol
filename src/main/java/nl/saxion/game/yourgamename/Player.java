package nl.saxion.game.yourgamename;

public class Player {
    String characterType; // knight of archer
    boolean canBlock;
    Cooldown dashCd;
    Cooldown abilityFlameSwordCd;
    Cooldown abilityShieldBashCd;
    Cooldown abilityPiercingShotCd;
    Cooldown abilityArrowRainCd;

    public Player(String characterType) {
        this.characterType = characterType;

        if (characterType.equals("knight")) {
            canBlock = true;
            dashCd = new Cooldown(2f);
            abilityFlameSwordCd = new Cooldown(5f);
            abilityShieldBashCd = new Cooldown(5f);
        } else if (characterType.equals("archer")) {
            canBlock = false;
            dashCd = new Cooldown(0.8f);
            abilityPiercingShotCd = new Cooldown(4f);
            abilityArrowRainCd = new Cooldown(4f);
        }
    }
}
