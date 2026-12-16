package entities;
/**
 * A speed power up in the level . Picking it up makes the player move faster for a few seconds
 * @author Zarifa
 */
public class SpeedBoost extends GameObject {
    private boolean consumed;

    public SpeedBoost(float x, float y) {
        super(x, y, 24f, 24f);
    }

    public boolean isConsumed() {
        return consumed;
    }
    public void consume(){
        consumed=true;
    }
    // Puts the power-up back in the level, used when the player dies.
    public void drop(){
        consumed = false;
    }
}
